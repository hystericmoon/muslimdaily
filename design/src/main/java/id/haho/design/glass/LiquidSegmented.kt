package id.haho.design.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import id.haho.design.motion.TabLensState
import id.haho.design.motion.rememberTabLens
import id.haho.design.motion.tabLensGestures
import id.haho.design.theme.HahoTheme

/** Width of one segment, px: the track minus its inset on both sides and the gaps, shared equally. */
internal fun segmentWidthPx(trackPx: Int, insetPx: Int, count: Int, gapPx: Int = 0): Float =
    ((trackPx - 2 * insetPx).coerceAtLeast(0) - gapPx * (count - 1).coerceAtLeast(0)).coerceAtLeast(0).toFloat() / count.coerceAtLeast(1)

/** How far the pill sits from the start edge of its resting place for [index]; mirrored in RTL (px). */
internal fun segmentOffsetPx(index: Int, segmentPx: Float, rtl: Boolean, gapPx: Float = 0f): Float =
    index * (segmentPx + gapPx) * (if (rtl) -1f else 1f)

/** The segment under [position] (px from the start edge of the first segment), clamped to the track. */
internal fun segmentSlotFor(position: Float, segmentPx: Float, gapPx: Float, count: Int): Int =
    if (count <= 0 || segmentPx + gapPx <= 0f) 0 else floor(position / (segmentPx + gapPx)).toInt().coerceIn(0, count - 1)

/** Pill offset (px) that centres it on a finger at [finger], kept inside the track (GlassLens clamps the centre to the options' centres). */
internal fun segmentFingerOffset(finger: Float, segmentPx: Float, gapPx: Float, count: Int): Float =
    (finger - segmentPx / 2f).coerceIn(0f, (count - 1).coerceAtLeast(0) * (segmentPx + gapPx))

/** The track's `p-1` (4 px). */
private val TrackInset = 4.dp

/** `gap-1` between two options. */
private val OptionGap = 4.dp

/** `px-4` of the `lg` size. */
private val OptionPadding = 16.dp

/**
 * A segmented switch as a capsule, ported from Liquid Glass UI's GlassTabs: a 5 % black (8 % white in
 * dark) track with a 4 dp inset and 4 dp between options, and a selection pill that fills its
 * option and moves as the library's lens ([rememberTabLens]): it swells 12 % wider and 35 % taller
 * while it travels, wobbles as it lands, opens when pressed, grows out of a press held on another
 * option, and follows a drag. The labels are SemiBold, `onSurface` when selected and
 * `onSurfaceVariant` otherwise, and change colour in 200 ms. Each option is a radio button
 * (selected state, 48 dp tall); [describe] replaces its spoken name ("title: option").
 */
@Composable
fun <T> LiquidSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    describe: ((T) -> String)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dark = HahoTheme.isDark
    val trackColor = if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)
    val index = options.indexOf(selected).coerceAtLeast(0)
    var trackPx by remember { mutableIntStateOf(0) }
    val insetPx = with(density) { TrackInset.roundToPx() }
    val gapPx = with(density) { OptionGap.roundToPx() }
    val segPx = segmentWidthPx(trackPx, insetPx, options.size, gapPx)
    val optionsRow: @Composable (Modifier, (T) -> Unit) -> Unit = { gestures, pick ->
        Row(
            Modifier.selectableGroup().then(gestures),
            horizontalArrangement = Arrangement.spacedBy(OptionGap),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val ink by animateColorAsState(
                    if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                    // `transition-colors duration-200`, Tailwind's default ease.
                    if (HahoTheme.motion.reduced) snap() else tween(200, easing = FastOutSlowInEasing),
                    label = "segmentInk",
                )
                val text = label(option)
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = HahoTheme.dimens.minTouchTarget)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        // No ripple: the lens is the press feedback.
                        .selectable(selected = isSelected, interactionSource = null, indication = null, role = Role.RadioButton, onClick = { pick(option) })
                        .then(if (describe != null) Modifier.semantics { contentDescription = describe(option) } else Modifier)
                        .padding(horizontal = OptionPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text,
                        style = MaterialTheme.typography.labelLarge,
                        color = ink,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = if (describe != null) Modifier.clearAndSetSemantics {} else Modifier,
                    )
                }
            }
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .background(trackColor, CircleShape)
            .onSizeChanged { trackPx = it.width }
            .padding(TrackInset)
            .height(IntrinsicSize.Min),
    ) {
        if (trackPx > 0) {
            // A new state once the track is measured, so the pill starts on its option instead of sliding in.
            key(true) {
                val innerPx = (trackPx - 2 * insetPx).toFloat()
                val lens = rememberTabLens(
                    rest = segmentOffsetPx(index, segPx, rtl, gapPx.toFloat()),
                    extent = segPx,
                    fingerOffset = { segmentFingerOffset(it, segPx, gapPx.toFloat(), options.size) * (if (rtl) -1f else 1f) },
                )
                SegmentPill(lens, with(density) { segPx.toDp() })
                optionsRow(
                    Modifier.tabLensGestures(
                        lens = lens,
                        horizontal = true,
                        slotAt = { segmentSlotFor(it, segPx, gapPx.toFloat(), options.size) },
                        selected = { index },
                        fingerOffset = { segmentFingerOffset(it, segPx, gapPx.toFloat(), options.size) * (if (rtl) -1f else 1f) },
                        rest = { segmentOffsetPx(index, segPx, rtl, gapPx.toFloat()) },
                        onSelect = { slot ->
                            lens.settle()
                            onSelect(options[slot])
                        },
                        toLogical = { if (rtl) innerPx - it else it },
                    ),
                    // A click chosen the option: glass that appeared under the press is its lens now.
                    { option ->
                        lens.settle()
                        onSelect(option)
                    },
                )
            }
        } else {
            optionsRow(Modifier, onSelect)
        }
    }
}

/** The selection pill: it fills its option, in the colour that reads against the track. */
@Composable
private fun SegmentPill(lens: TabLensState, width: androidx.compose.ui.unit.Dp) {
    val scheme = MaterialTheme.colorScheme
    // The pill must read against the track: the lightest surface in light, the highest in dark, lifted by a soft shadow.
    val dark = HahoTheme.isDark
    val pillColor = if (dark) scheme.surfaceContainerHighest else scheme.surfaceContainerLowest
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.5f else 0.22f)
    Box(
        Modifier
            .width(width)
            .fillMaxHeight()
            .graphicsLayer {
                translationX = lens.offset
                scaleX = lens.scaleAlong()
                scaleY = lens.scaleAcross()
                alpha = lens.alpha
            }
            .shadow(3.dp, CircleShape, ambientColor = shadowColor, spotColor = shadowColor)
            .background(pillColor, CircleShape)
            // A shadow does not show on dark: a faint rim carries the edge there.
            .then(if (dark) Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape) else Modifier),
    )
}
