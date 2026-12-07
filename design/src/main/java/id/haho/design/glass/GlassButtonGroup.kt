package id.haho.design.glass

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.layout.layout
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.delay

/**
 * Related actions in ONE body of glass (Liquid Glass UI, glass-button-group.tsx): the items share a
 * single glass, press one and the whole body grows and is lit from where the finger landed.
 *
 * Items are plain (no glass of their own): [GlassButtonGroupScope.item], [GlassButtonGroupScope.separator].
 * Ported (px = dp): item padding md 14 / text 14 / gap 8; separator 1 dp at 20 % of the content colour,
 * half an item tall, 2 dp beside it (vertical group: 10 dp beside, 2 dp above and below); a word revealed
 * under focus or a finger comes in over 320 ms, cubic-bezier(.4,0,.6,1), and stays 1200 ms after the
 * finger lifts (TOUCH_HOLD). Items are at least 48 dp tall (the library's 40 dp would break the touch rule).
 *
 * The body is a pill (a vertical group: [verticalCorner] corners). [kind] is the glass look.
 * The shared press is [glassButtonPress]; each item forwards its press, moved to the body's
 * coordinates, to the body's interaction source.
 */
@Composable
fun GlassButtonGroup(
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
    fill: Boolean = false,
    kind: GlassButtonKind = GlassButtonKind.Tonal,
    verticalCorner: androidx.compose.ui.unit.Dp = 16.dp,
    enabled: Boolean = true,
    content: GlassButtonGroupScope.() -> Unit,
) {
    val scope = GlassButtonGroupScope().apply(content)
    val source = remember { MutableInteractionSource() }
    val shape = if (vertical) RoundedCornerShape(verticalCorner) else CircleShape
    val outlined = kind == GlassButtonKind.Outlined
    val body = modifier
        .let { if (fill) it.fillMaxWidth() else it }
        .glassButtonPress(source, shape)
        .glassButtonSurface(shape, kind, enabled, rim = !outlined)
        .let { if (outlined) it.border(1.dp, glassOutline(enabled), shape) else it }
    val on = MaterialTheme.colorScheme.onSurface
    CompositionLocalProvider(LocalContentColor provides on) {
        ProvideTextStyle(GlassButtonSize.Md.labelStyle) {
            if (vertical) {
                Column(body.width(IntrinsicSize.Max)) { scope.parts.forEach { it(ItemEnv(source, true, fill, this, null)) } }
            } else {
                Row(body, verticalAlignment = Alignment.CenterVertically) { scope.parts.forEach { it(ItemEnv(source, false, fill, null, this)) } }
            }
        }
    }
}

@Composable
private fun glassOutline(enabled: Boolean) = MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 1f else 0.38f)

internal class ItemEnv(
    val body: MutableInteractionSource,
    val vertical: Boolean,
    val fill: Boolean,
    val column: androidx.compose.foundation.layout.ColumnScope?,
    val row: RowScope?,
)

/** Collects the items of a [GlassButtonGroup]. */
class GlassButtonGroupScope internal constructor() {
    internal val parts = mutableListOf<@Composable (ItemEnv) -> Unit>()

    /** A hairline between two items; it turns with the group. */
    fun separator() {
        parts += { env ->
            val line = Modifier.alpha(0.2f)
            val colour = LocalContentColor.current
            if (env.vertical) Box(line.padding(horizontal = 10.dp, vertical = 2.dp).fillMaxWidth().height(1.dp).background(colour))
            else Box(line.padding(horizontal = 2.dp).width(1.dp).height(24.dp).background(colour))
        }
    }

    /**
     * One item. Give an icon-only item a [reveal] word: it is shown beside the icon while the item has
     * focus or a finger on it, and the body grows with it. [content] is the icon (or the label).
     */
    fun item(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        reveal: String? = null,
        content: @Composable RowScope.() -> Unit,
    ) {
        parts += { env -> GroupItem(env, onClick, modifier, enabled, reveal, content) }
    }
}

@Composable
private fun GroupItem(
    env: ItemEnv,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    reveal: String?,
    content: @Composable RowScope.() -> Unit,
) {
    val own = remember { MutableInteractionSource() }
    var offset by remember { mutableStateOf(Offset.Zero) }
    // The item's press is the body's: moved into the body's coordinates and forwarded.
    var pressed by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(own) {
        var last: PressInteraction.Press? = null
        own.interactions.collect { i ->
            when (i) {
                is PressInteraction.Press -> {
                    val moved = PressInteraction.Press(i.pressPosition + offset)
                    last = moved; env.body.emit(moved); pressed = true; held = true
                }
                is PressInteraction.Release -> { last?.let { env.body.emit(PressInteraction.Release(it)) }; pressed = false }
                is PressInteraction.Cancel -> { last?.let { env.body.emit(PressInteraction.Cancel(it)) }; pressed = false }
                else -> Unit
            }
        }
    }
    // A word a finger brought stays 1200 ms after it lifts (TOUCH_HOLD).
    LaunchedEffect(pressed) { if (!pressed && held) { delay(TOUCH_HOLD_MS); held = false } }
    val open = reveal != null && (focused || pressed || held)
    val reduced = HahoTheme.motion.reduced
    val on = LocalContentColor.current
    val tint = if (enabled) on else on.copy(alpha = 0.38f)
    val padX = if (reveal != null) 0.dp else ITEM_PAD
    val spec = if (reduced) snap<Float>() else tween(REVEAL_MS, easing = RevealEase)
    val word by animateFloatAsState(if (open) 1f else 0f, spec, label = "reveal")
    val sized = if (env.fill && env.row != null) with(env.row) { Modifier.weight(1f) } else Modifier
    Box(
        sized.then(modifier)
            .heightIn(min = HahoTheme.dimens.minTouchTarget)
            .widthIn(min = HahoTheme.dimens.minTouchTarget)
            .onGloballyPositioned { offset = it.positionInParent() }
            .onFocusChanged { focused = it.isFocused }
            .semantics { if (reveal != null) contentDescription = reveal }
            .clickable(interactionSource = own, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            Row(
                Modifier.padding(horizontal = if (reveal != null) ITEM_PAD * word else padX),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ITEM_GAP),
            ) {
                content()
                if (reveal != null && word > 0.01f) {
                    Text(
                        reveal, maxLines = 1, softWrap = false,
                        modifier = Modifier.alpha(word).animateWord(word),
                    )
                }
            }
        }
    }
}

/** The word's width follows [fraction] of its own width (layout width scaled: 0 = none). */
private fun Modifier.animateWord(fraction: Float): Modifier = this.layout { m, c ->
    val p = m.measure(c.copy(minWidth = 0))
    val w = (p.width * fraction).toInt()
    layout(w, p.height) { p.placeRelative(0, 0) }
}

private val RevealEase = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)
private const val REVEAL_MS = 320
private const val TOUCH_HOLD_MS = 1200L
private val ITEM_PAD = 14.dp
private val ITEM_GAP = 8.dp
