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
import id.haho.design.motion.liquidIndicator
import id.haho.design.motion.rememberLiquidIndicator
import id.haho.design.theme.HahoTheme

/** Width of one segment, px: the track minus its inset on both sides, shared equally. */
internal fun segmentWidthPx(trackPx: Int, insetPx: Int, count: Int): Float =
    (trackPx - 2 * insetPx).coerceAtLeast(0).toFloat() / count.coerceAtLeast(1)

/** How far the pill sits from the start edge of its resting place for [index]; mirrored in RTL (px). */
internal fun segmentOffsetPx(index: Int, segmentPx: Float, rtl: Boolean): Float =
    index * segmentPx * (if (rtl) -1f else 1f)

private val TrackInset = 4.dp

/**
 * A segmented switch as a capsule: a `surfaceContainerHigh` track with a `secondaryContainer`
 * selection pill that slides to the chosen option with the liquid indicator (stretch, then a soft
 * settle). The selected label is `onSurface` SemiBold, the others `onSurfaceVariant` Medium. Each option is a radio
 * button (selected state, 48 dp tall); [describe] replaces its spoken name ("title: option").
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
    // The pill must read against the track: the lightest surface in light, the highest in dark, lifted by a soft shadow.
    val dark = HahoTheme.isDark
    val pillColor = if (dark) scheme.surfaceContainerHighest else scheme.surfaceContainerLowest
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.5f else 0.22f)
    val index = options.indexOf(selected).coerceAtLeast(0)
    var trackPx by remember { mutableIntStateOf(0) }
    val insetPx = with(density) { TrackInset.roundToPx() }
    val segPx = segmentWidthPx(trackPx, insetPx, options.size)
    Box(
        modifier
            .fillMaxWidth()
            .background(scheme.surfaceContainerHigh, CircleShape)
            .onSizeChanged { trackPx = it.width }
            .padding(TrackInset)
            .height(IntrinsicSize.Min),
    ) {
        if (trackPx > 0) {
            // A new state once the track is measured, so the pill starts on its option instead of sliding in.
            key(true) {
                val indicator = rememberLiquidIndicator(segmentOffsetPx(index, segPx, rtl))
                Box(
                    Modifier
                        .width(with(density) { segPx.toDp() })
                        .fillMaxHeight()
                        .liquidIndicator(indicator)
                        .shadow(3.dp, CircleShape, ambientColor = shadowColor, spotColor = shadowColor)
                        .background(pillColor, CircleShape)
                        // A shadow does not show on dark: a faint rim carries the edge there.
                        .then(if (dark) Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape) else Modifier),
                )
            }
        }
        Row(Modifier.selectableGroup()) {
            options.forEach { option ->
                val isSelected = option == selected
                val ink by animateColorAsState(
                    if (isSelected) scheme.onSurface else scheme.onSurfaceVariant,
                    HahoTheme.motion.fade(),
                    label = "segmentInk",
                )
                val text = label(option)
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = HahoTheme.dimens.minTouchTarget)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                        .then(if (describe != null) Modifier.semantics { contentDescription = describe(option) } else Modifier)
                        .padding(horizontal = HahoTheme.spacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text,
                        style = MaterialTheme.typography.labelLarge,
                        color = ink,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = if (describe != null) Modifier.clearAndSetSemantics {} else Modifier,
                    )
                }
            }
        }
    }
}
