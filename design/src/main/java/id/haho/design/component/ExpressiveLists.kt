package id.haho.design.component

import androidx.compose.foundation.layout.Arrangement
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonSize
import id.haho.design.glass.glassButtonPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.remember
import id.haho.design.glass.NoElevation
import id.haho.design.glass.glassButtonColors
import id.haho.design.glass.glassButtonSurface
import id.haho.design.glass.glassOutlineBorder
import id.haho.design.theme.SquircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme

/** Shapes and sizes shared by [ListGroup] and the connected [ActionButtonGroup]. */
object ListGroupDefaults {
    /** Gap between the items of one group. */
    val ItemGap: Dp = 2.dp

    /** Corner of a group's outer edge. */
    val OuterCorner: Dp = 16.dp

    /** Corner where two items of a group meet. */
    val InnerCorner: Dp = 4.dp

    /**
     * Shape of item [index] of [count] in a column: 16 dp on the outer corners of the first and last
     * item, 4 dp where items meet. A single item gets 16 dp all round. For lazy lists that cannot
     * use [ListGroup], pass this to [ListGroupItem] and use `Arrangement.spacedBy(ItemGap)`.
     */
    fun itemShape(index: Int, count: Int): Shape {
        val top = if (index == 0) OuterCorner else InnerCorner
        val bottom = if (index == count - 1) OuterCorner else InnerCorner
        return SquircleShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
    }
}

/** Collects the items of a [ListGroup]. */
class ListGroupScope internal constructor() {
    internal val entries = mutableListOf<@Composable (Shape) -> Unit>()

    /** A ready-made row: [headline], optional [supporting] line, [leading] and [trailing] slots. */
    fun item(
        headline: String,
        modifier: Modifier = Modifier,
        supporting: String? = null,
        onClick: (() -> Unit)? = null,
        selected: Boolean = false,
        leading: (@Composable () -> Unit)? = null,
        trailing: (@Composable () -> Unit)? = null,
    ) {
        entries += { shape ->
            ListGroupItem(
                shape = shape,
                modifier = modifier,
                onClick = onClick,
                selected = selected,
                headline = { Text(headline) },
                supporting = supporting?.let { { Text(it) } },
                leading = leading,
                trailing = trailing,
            )
        }
    }

    /** Any other row; the group hands it the shape for its position. Wrap it in [ListGroupItem]. */
    fun custom(content: @Composable (Shape) -> Unit) {
        entries += content
    }
}

/**
 * Material 3 Expressive grouped list, the 1.30.0 replacement for the old settings cards. Items sit
 * in one column with 2 dp gaps; the group has 16 dp outer corners and 4 dp inner corners, and each
 * item is an opaque `surfaceContainer` container. Material3 1.4.0 has no segmented list item, so
 * this builds it from [ListItem] and shapes. Gutter padding is the caller's job.
 */
@Composable
fun ListGroup(
    modifier: Modifier = Modifier,
    content: ListGroupScope.() -> Unit,
) {
    val scope = ListGroupScope().apply(content)
    val count = scope.entries.size
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ListGroupDefaults.ItemGap)) {
        scope.entries.forEachIndexed { index, entry -> entry(ListGroupDefaults.itemShape(index, count)) }
    }
}

/**
 * One row of a [ListGroup] (or of a lazy list that uses [ListGroupDefaults.itemShape]). Tappable
 * when [onClick] is set; [selected] tints it with `secondaryContainer`. Minimum height is the touch
 * target. The text keeps M3 `ListItem` styles; the Arabic of a dua is never put in here.
 */
@Composable
fun ListGroupItem(
    shape: Shape,
    headline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    supporting: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val container = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer
    val row = @Composable {
        ListItem(
            headlineContent = headline,
            supportingContent = supporting,
            leadingContent = leading,
            trailingContent = trailing,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.heightIn(min = HahoTheme.dimens.largeTouchTarget),
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = container,
            modifier = modifier.fillMaxWidth().semantics { role = Role.Button },
        ) { row() }
    } else {
        Surface(shape = shape, color = container, modifier = modifier.fillMaxWidth()) { row() }
    }
}

/** The look of a button in an [ActionButtonGroup]. */
enum class ActionButtonKind { Filled, Tonal, Outlined }

/** Collects the buttons of an [ActionButtonGroup]. */
class ActionButtonGroupScope internal constructor() {
    internal val buttons = mutableListOf<@Composable (Shape, Modifier) -> Unit>()

    /** One button. [kind] `Filled` is the main action, `Tonal` a quieter one, `Outlined` the quietest. */
    fun button(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        kind: ActionButtonKind = ActionButtonKind.Tonal,
        content: @Composable RowScope.() -> Unit,
    ) {
        buttons += { shape, weight ->
            val source = remember { MutableInteractionSource() }
            val m = weight.then(modifier).heightIn(min = HahoTheme.dimens.minTouchTarget).glassButtonPress(source, shape)
            val label = GlassButtonSize.Md
            val padding = label.padding
            val body: @Composable RowScope.() -> Unit = { ProvideTextStyle(label.labelStyle) { content() } }
            when (kind) {
                ActionButtonKind.Filled -> Button(
                    onClick, m.glassButtonSurface(shape, GlassButtonKind.Filled, enabled), enabled, shape,
                    colors = glassButtonColors(), elevation = NoElevation, contentPadding = padding,
                    interactionSource = source, content = body,
                )
                ActionButtonKind.Tonal -> FilledTonalButton(
                    onClick, m.glassButtonSurface(shape, GlassButtonKind.Tonal, enabled), enabled, shape,
                    colors = glassButtonColors(), elevation = NoElevation, contentPadding = padding,
                    interactionSource = source, content = body,
                )
                ActionButtonKind.Outlined -> OutlinedButton(
                    onClick, m.glassButtonSurface(shape, GlassButtonKind.Outlined, enabled, rim = false), enabled, shape,
                    colors = glassButtonColors(), border = glassOutlineBorder(enabled), contentPadding = padding,
                    interactionSource = source, content = body,
                )
            }
        }
    }
}

/**
 * Action row of 2 or 3 buttons as a connected button group: 2 dp gaps, full-round outer corners and
 * 4 dp inner corners. At 150 % text ([stacked]) the buttons stack in a column with 16 dp outer
 * corners so labels keep whole words. Material3 1.4.0 has no `ButtonGroup`, so this is built from
 * the plain M3 buttons. For choose-one pickers use `LiquidSegmented`, not this.
 */
@Composable
fun ActionButtonGroup(
    modifier: Modifier = Modifier,
    stacked: Boolean = isLargeFontScale(),
    content: ActionButtonGroupScope.() -> Unit,
) {
    val scope = ActionButtonGroupScope().apply(content)
    val count = scope.buttons.size
    val gap = ListGroupDefaults.ItemGap
    val inner = ListGroupDefaults.InnerCorner
    if (stacked) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
            scope.buttons.forEachIndexed { i, b -> b(ListGroupDefaults.itemShape(i, count), Modifier.fillMaxWidth()) }
        }
    } else {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            scope.buttons.forEachIndexed { i, b ->
                val shape = SquircleShape(
                    topStart = if (i == 0) CornerSize(50) else CornerSize(inner),
                    topEnd = if (i == count - 1) CornerSize(50) else CornerSize(inner),
                    bottomEnd = if (i == count - 1) CornerSize(50) else CornerSize(inner),
                    bottomStart = if (i == 0) CornerSize(50) else CornerSize(inner),
                )
                b(shape, Modifier.weight(1f))
            }
        }
    }
}
