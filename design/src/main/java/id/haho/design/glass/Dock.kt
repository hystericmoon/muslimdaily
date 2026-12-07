package id.haho.design.glass

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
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

    /** One inactive tab on a phone: icon only, still above the 48 dp minimum. */
    val InactiveTab = 56.dp

    /** Space at each side of the icon in a tab (the icon is centred in an inactive tab). */
    val IconPad = (InactiveTab - 24.dp) / 2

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
private val LabelGap = 6.dp
private val LabelMaxWidth = 72.dp
private const val LabelMaxScale = 1.3f
private const val RimAlpha = 0.6f

/** Start offset (px) of each tab, given each tab's extent along the dock. */
internal fun dockStarts(extents: List<Float>): List<Float> {
    var at = 0f
    return extents.map { val start = at; at += it; start }
}

/** Index of the tab whose span holds [position] (px from the first tab's edge), clamped to the dock. */
internal fun dockSlotFor(position: Float, extents: List<Float>): Int {
    if (extents.isEmpty()) return 0
    var end = 0f
    extents.forEachIndexed { index, extent ->
        end += extent
        if (position < end) return index
    }
    return extents.lastIndex
}

/** Lens offset (px, its start edge) that centres the lens on a finger at [finger], kept inside the dock. */
internal fun dockLensOffset(finger: Float, extents: List<Float>, active: Int): Float {
    val lens = extents.getOrElse(active) { 0f }
    return (finger - lens / 2f).coerceIn(0f, (extents.sum() - lens).coerceAtLeast(0f))
}

/** How much of a tab at [slotStart] (extent [slotExtent]) a lens at [lensOffset] (extent [lensExtent]) covers: 1 when it spans it, 0 when clear. */
internal fun dockCoverage(lensOffset: Float, lensExtent: Float, slotStart: Float, slotExtent: Float): Float {
    if (slotExtent <= 0f) return 0f
    val overlap = minOf(lensOffset + lensExtent, slotStart + slotExtent) - maxOf(lensOffset, slotStart)
    return (overlap / slotExtent).coerceIn(0f, 1f)
}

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
    val density = LocalDensity.current

    // The slot the lens rests on. A tap or a drag release sets it at once (the screen follows a
    // moment later); a screen change from elsewhere (a deep link) moves it through [selectedIndex].
    var slot by remember { mutableIntStateOf(selectedIndex.coerceAtLeast(0)) }
    LaunchedEffect(selectedIndex) { if (selectedIndex >= 0) slot = selectedIndex }
    val activeIndex = if (selectedIndex >= 0) slot else -1

    // Width of the selected tab with its label (phone dock only; the side dock stays icon only).
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium
    val labels = items.map { it.label }
    val labelWidths: List<Dp> = remember(labels, labelStyle, density.density, density.fontScale, horizontal) {
        if (!horizontal) {
            emptyList()
        } else {
            val capped = Density(density.density, density.fontScale.coerceAtMost(LabelMaxScale))
            labels.map { text ->
                val px = measurer.measure(text, labelStyle, maxLines = 1, softWrap = false, density = capped).size.width
                with(density) { px.toDp() }.coerceAtMost(LabelMaxWidth) + 2.dp
            }
        }
    }
    fun activeExtent(index: Int): Dp = DockDefaults.IconPad * 2 + IconSize + LabelGap + labelWidths[index]
    fun restingExtent(index: Int): Dp = when {
        !horizontal -> DockDefaults.Slot
        index == activeIndex -> activeExtent(index)
        else -> DockDefaults.InactiveTab
    }
    // The selected tab grows to hold its label; the others give the room back.
    val extents: List<Dp> = items.indices.map { animateDpAsState(restingExtent(it), motion.layout(), label = "dockTab$it").value }
    val targetPx = items.indices.map { with(density) { restingExtent(it).toPx() } }
    val startsPx = dockStarts(with(density) { extents.map { it.toPx() } })

    // Finger position along the dock while dragging, px from its first tab's edge.
    var finger by remember { mutableStateOf<Float?>(null) }
    val target = finger?.let { dockLensOffset(it, targetPx, slot) } ?: dockStarts(targetPx).getOrElse(slot) { 0f }
    val lens = rememberLiquidIndicator(target)
    val lensAlpha by animateFloatAsState(if (selectedIndex >= 0) 1f else 0f, motion.fade(), label = "dockLens")
    val lensExtent = extents.getOrElse(slot) { DockDefaults.Slot }
    val lensExtentPx = with(density) { lensExtent.toPx() }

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
    val span = extents.fold(0.dp) { sum, extent -> sum + extent }
    val sized = if (horizontal) Modifier.size(span, DockDefaults.Slot) else Modifier.size(DockDefaults.Slot, span)
    val ends = if (horizontal) Modifier.padding(horizontal = DockDefaults.EndPadding, vertical = DockDefaults.CrossPadding) else Modifier.padding(horizontal = DockDefaults.CrossPadding, vertical = DockDefaults.EndPadding)

    Box(modifier.glassSurface(CircleShape, tier = tier).then(ends)) {
        Box(
            sized.pointerInput(targetPx, horizontal) {
                val start: (Offset) -> Unit = { finger = (if (horizontal) it.x else it.y) }
                val end: () -> Unit = {
                    val at = finger
                    finger = null
                    if (at != null) {
                        val landed = dockSlotFor(at, targetPx)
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
                    items.forEachIndexed { index, item ->
                        DockTabContent(
                            icon = item.selectedIcon,
                            tint = MaterialTheme.colorScheme.onSurface,
                            label = item.label,
                            labelWidth = labelWidths.getOrElse(index) { 0.dp },
                            labelAlpha = if (index == activeIndex) labelProgress(extents[index]) else 0f,
                            horizontal = horizontal,
                            modifier = Modifier.dockTabSize(horizontal, extents[index]),
                        )
                    }
                }
            } else {
                DockLens(tier, horizontal, lensExtent, lensBlock)
            }
            DockAxis(horizontal, Modifier.selectableGroup()) {
                items.forEachIndexed { index, item ->
                    DockTab(
                        item = item,
                        selected = selectedIndex == index,
                        lensOn = selectedIndex >= 0 && slot == index,
                        tier = tier,
                        horizontal = horizontal,
                        extent = extents[index],
                        labelWidth = labelWidths.getOrElse(index) { 0.dp },
                        fadeUnderLens = if (lensTier) {
                            { 1f - dockCoverage(lens.offset, lensExtentPx, startsPx[index], with(density) { extents[index].toPx() }) * lensAlpha }
                        } else {
                            null
                        },
                        onClick = { select(index) },
                    )
                }
            }
            if (lensTier) DockLensGlass(iconBackdrop, horizontal, lensExtent, lensBlock)
            // The badge stays above the lens.
            DockAxis(horizontal, Modifier.clearAndSetSemantics { }) {
                items.forEachIndexed { index, item ->
                    Box(Modifier.dockTabSize(horizontal, extents[index])) {
                        if (item.badge > 0) {
                            val badgeModifier = if (horizontal) {
                                Modifier.align(Alignment.TopStart).padding(top = 10.dp, start = DockDefaults.IconPad + IconSize - 8.dp)
                            } else {
                                Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp)
                            }
                            Badge(badgeModifier) { Text(item.badge.toString()) }
                        }
                    }
                }
            }
        }
    }
}

/** 0 at the icon-only width, 1 at the full width of a tab holding its label. */
private fun labelProgress(extent: Dp): Float =
    ((extent - DockDefaults.InactiveTab) / (DockDefaults.InactiveTab * 0.5f)).coerceIn(0f, 1f)

private fun Modifier.dockTabSize(horizontal: Boolean, extent: Dp): Modifier =
    if (horizontal) size(extent, DockDefaults.Slot) else size(DockDefaults.Slot)

@Composable
private fun DockAxis(horizontal: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    if (horizontal) Row(modifier) { content() } else Column(modifier) { content() }
}

/**
 * Icon, and on the phone dock the label to its right. The icon keeps its place while the tab grows,
 * so only the label appears. The label shrinks to fit [labelWidth] rather than wrap.
 */
@Composable
private fun DockTabContent(
    icon: Int,
    tint: Color,
    label: String,
    labelWidth: Dp,
    labelAlpha: Float,
    horizontal: Boolean,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    labelFade: () -> Float = { 1f },
) {
    if (!horizontal) {
        Box(modifier, Alignment.Center) { Icon(painterResource(icon), null, iconModifier.size(IconSize), tint = tint) }
        return
    }
    Box(modifier.clipToBounds(), Alignment.CenterStart) {
        Row(
            Modifier.padding(start = DockDefaults.IconPad).wrapContentWidth(Alignment.Start, unbounded = true),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), null, iconModifier.size(IconSize), tint = tint)
            if (labelAlpha > 0f) {
                val labelDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(labelDensity.density, fontScale = labelDensity.fontScale.coerceAtMost(LabelMaxScale)),
                ) {
                    val style = MaterialTheme.typography.labelMedium
                    BasicText(
                        text = label,
                        style = style,
                        color = ColorProducer { tint },
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                        modifier = Modifier
                            .padding(start = LabelGap)
                            .width(labelWidth)
                            .graphicsLayer { alpha = labelAlpha * labelFade() },
                    )
                }
            }
        }
    }
}

@Composable
private fun DockTab(
    item: DockItem,
    selected: Boolean,
    lensOn: Boolean,
    tier: GlassTier,
    horizontal: Boolean,
    extent: Dp,
    labelWidth: Dp,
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
        DockTabContent(
            icon = if (lensOn) item.selectedIcon else item.icon,
            tint = tint,
            label = item.label,
            labelWidth = labelWidth,
            labelAlpha = if (lensOn) labelProgress(extent) else 0f,
            horizontal = horizontal,
            iconModifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = fadeUnderLens?.invoke() ?: 1f
            },
            // The label fades under the lens too; otherwise the lens's magnified copy doubles it.
            labelFade = { fadeUnderLens?.invoke() ?: 1f },
            modifier = Modifier
                .dockTabSize(horizontal, extent)
                // No ripple: it filled the whole square slot and stayed behind while the lens slid away.
                // The lens itself (and the haptic tick) is the press feedback.
                .selectable(selected = selected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick)
                .semantics { contentDescription = description },
        )
    }
}

/** The soft halo around the lens, in `primary` at 12%: a round glow, or a pill behind a lens that holds a label. */
private fun Modifier.dockHalo(primary: Color): Modifier = drawBehind {
    if (size.width > size.height * 1.05f) {
        drawRoundRect(primary.copy(alpha = 0.12f), cornerRadius = CornerRadius(size.height / 2f))
    } else {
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
}

private fun rimBrush() = Brush.verticalGradient(listOf(Color.White.copy(alpha = RimAlpha), Color.White.copy(alpha = 0.08f)))

/** The wrapper a lens sits in: one tab wide (the selected tab with its label on the phone dock). */
private fun Modifier.lensSlot(horizontal: Boolean, extent: Dp): Modifier =
    if (horizontal) size(extent, DockDefaults.Slot) else size(DockDefaults.Slot)

/** Width of the droplet inside a tab of [extent]: 6 dp clear at each end, never below the round lens. */
private fun lensWidth(horizontal: Boolean, extent: Dp): Dp =
    if (horizontal) (extent - 12.dp).coerceAtLeast(DockDefaults.LensSize) else DockDefaults.LensSize

/** BLUR and SOLID tiers: a droplet under the icons, no refraction. */
@Composable
private fun DockLens(tier: GlassTier, horizontal: Boolean, extent: Dp, lensBlock: GraphicsLayerScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill = when (tier) {
        GlassTier.SOLID -> colors.secondaryContainer
        else -> Color.White.copy(alpha = if (HahoTheme.isDark) 0.12f else 0.45f)
    }
    Box(Modifier.lensSlot(horizontal, extent)) {
        Box(Modifier.align(Alignment.Center).size(if (horizontal) lensWidth(true, extent) + 12.dp else HaloSize, HaloSize).graphicsLayer(lensBlock).dockHalo(colors.primary))
        Box(
            Modifier
                .align(Alignment.Center)
                .size(lensWidth(horizontal, extent), DockDefaults.LensSize)
                .graphicsLayer(lensBlock)
                .background(fill, CircleShape)
                .border(1.dp, rimBrush(), CircleShape),
        )
    }
}

/** LENS tier: the droplet drawn over the icons, refracting the hidden copy of them. */
@Composable
private fun DockLensGlass(backdrop: com.kyant.backdrop.backdrops.LayerBackdrop, horizontal: Boolean, extent: Dp, lensBlock: GraphicsLayerScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    // A lens that holds a label is a wide pill: magnifying it pushes the icon and the label's end into
    // the bent rim, so the pill shows the tab at its own size with a thinner rim.
    val pill = horizontal && extent > DockDefaults.InactiveTab * 1.1f
    val magnify = if (pill) 1f else DockDefaults.Magnify
    val bend = if (pill) 4.dp else 9.dp
    Box(Modifier.lensSlot(horizontal, extent)) {
        Box(Modifier.align(Alignment.Center).size(if (horizontal) lensWidth(true, extent) + 12.dp else HaloSize, HaloSize).graphicsLayer(lensBlock).dockHalo(colors.primary))
        Box(
            Modifier
                .align(Alignment.Center)
                .size(lensWidth(horizontal, extent), DockDefaults.LensSize)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        lens(refractionHeight = bend.toPx(), refractionAmount = bend.toPx())
                    },
                    highlight = null,
                    shadow = null,
                    layerBlock = lensBlock,
                    onDrawBackdrop = { draw ->
                        withTransform({ scale(magnify, magnify, Offset(size.width / 2f, size.height / 2f)) }) { draw() }
                    },
                    onDrawSurface = {
                        // A faint inner highlight, brightest at the top.
                        drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f))), cornerRadius = CornerRadius(size.height / 2f))
                    },
                    onDrawFront = {
                        val width = 1.2.dp.toPx()
                        drawRoundRect(
                            rimBrush(),
                            topLeft = Offset(width / 2f, width / 2f),
                            size = Size(size.width - width, size.height - width),
                            cornerRadius = CornerRadius((size.height - width) / 2f),
                            style = Stroke(width),
                        )
                    },
                ),
        )
    }
}

/** What the dock covers at the bottom of the screen (zero when it is hidden or at the side). */
@Composable
fun dockBottom(): Dp = LocalDockInset.current.calculateBottomPadding()
