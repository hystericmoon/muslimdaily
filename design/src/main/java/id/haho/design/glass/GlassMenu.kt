package id.haho.design.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import id.haho.design.motion.lerpFloat
import id.haho.design.motion.liquidIndicator
import id.haho.design.motion.rememberLiquidIndicator
import id.haho.design.motion.rememberMorph
import id.haho.design.theme.HahoTheme

private val MenuShape = RoundedCornerShape(16.dp)
private val ShadowRoom = 12.dp
private const val MENU_FROM_SCALE = 0.9f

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
    var top by mutableFloatStateOf(0f)
    var height by mutableFloatStateOf(0f)
    var active by mutableStateOf(false)
}

internal val LocalMenuHighlight = staticCompositionLocalOf<MenuHighlight?> { null }

/**
 * A menu item: Material's `DropdownMenuItem` (text in `onSurface`) that also tells the menu where
 * the finger, pointer or keyboard focus is, so the highlight pill can glide to it.
 */
@Composable
fun GlassMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val highlight = LocalMenuHighlight.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val hovered by source.collectIsHoveredAsState()
    var top by remember { mutableFloatStateOf(0f) }
    var height by remember { mutableFloatStateOf(0f) }
    val on = enabled && (pressed || focused || hovered)
    if (highlight != null && on) {
        highlight.top = top
        highlight.height = height
    }
    DisposableEffect(on) {
        if (on) highlight?.active = true
        onDispose { if (on) highlight?.active = false }
    }
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        modifier = modifier.onGloballyPositioned {
            top = it.positionInParent().y
            height = it.size.height.toFloat()
        },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        interactionSource = source,
    )
}

/**
 * The menu surface and its items, without a popup (so screenshots and accessibility checks can
 * draw it inline): rounded 16 dp, opaque `surfaceContainer` with the rim and shadow (popups are
 * windows of their own and cannot sample the app), and a soft pill that glides between items.
 */
@Composable
fun GlassMenuPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val dark = HahoTheme.isDark
    val highlight = remember { MenuHighlight() }
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
    Box(
        modifier
            .shadow(8.dp, MenuShape, ambientColor = shadowColor, spotColor = shadowColor)
            .background(MaterialTheme.colorScheme.surfaceContainer, MenuShape)
            .border(BorderStroke(1.dp, glassRim(dark)), MenuShape),
    ) {
        Box(
            Modifier
                .padding(vertical = 8.dp)
                .widthIn(min = 112.dp, max = 280.dp)
                .width(IntrinsicSize.Max)
                .verticalScroll(rememberScrollState()),
        ) {
            val indicator = rememberLiquidIndicator(highlight.top)
            val alpha by animateFloatAsState(if (highlight.active) 1f else 0f, HahoTheme.motion.fade(), label = "menuHighlight")
            val heightDp = with(LocalDensity.current) { highlight.height.toDp() }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(heightDp)
                    .graphicsLayer { this.alpha = alpha }
                    .liquidIndicator(indicator, Orientation.Vertical)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
            )
            CompositionLocalProvider(LocalMenuHighlight provides highlight) {
                Column(Modifier.width(IntrinsicSize.Max)) { content() }
            }
        }
    }
}

/**
 * The app's dropdown and overflow menu. Opens from its anchor with the morph spring (scale from 0.9,
 * origin at the anchor, fade) and closes the same way back.
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable () -> Unit,
) {
    val morph = rememberMorph(expanded)
    if (!expanded && morph.progress <= 0.001f) return
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(TransformOrigin(0.5f, 0f)) }
    val provider = remember(density, offset) {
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
                    IntOffset(with(density) { offset.x.roundToPx() }, with(density) { offset.y.roundToPx() }),
                    layoutDirection == LayoutDirection.Rtl,
                    inset,
                    with(density) { 8.dp.roundToPx() },
                )
                val px = ((anchorBounds.center.x - pos.x).toFloat() / popupContentSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                val below = pos.y + inset >= anchorBounds.bottom - 1
                origin = TransformOrigin(px, if (below) 0f else 1f)
                return pos
            }
        }
    }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = true)) {
        Box(
            Modifier
                .padding(ShadowRoom)
                .graphicsLayer {
                    val p = morph.progress
                    val s = lerpFloat(MENU_FROM_SCALE, 1f, p)
                    scaleX = s
                    scaleY = s
                    alpha = p.coerceIn(0f, 1f)
                    transformOrigin = origin
                },
        ) {
            GlassMenuPanel(modifier) { content() }
        }
    }
}
