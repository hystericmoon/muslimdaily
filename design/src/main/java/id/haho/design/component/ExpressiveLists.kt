package id.haho.design.component

import id.haho.design.glass.enterReveal
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import id.haho.design.theme.SquircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import id.haho.design.glass.LocalInGroupCard
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.glass.glassCardContainer
import id.haho.design.glass.glassCardSurface
import id.haho.design.theme.HahoTheme

/** Shapes and sizes shared by [ListGroup]. */
object ListGroupDefaults {
    /** Gap between the items of one group. */
    val ItemGap: Dp = 2.dp

    /** Space inside a one-card group above its first row and below its last (owner, 11 Dec 2026). */
    val GroupPadding: Dp = 8.dp

    /** Space between a one-card group's sides and its rows. */
    val RowInset: Dp = 8.dp

    /** Corner of a row inside a one-card group (all four corners). */
    val RowCorner: Dp = 12.dp

    /** Corner of a group's outer edge. */
    val OuterCorner: Dp = 16.dp

    /** Corner where two items of a group meet. */
    val InnerCorner: Dp = 4.dp

    /**
     * Shape of item [index] of [count] in a column: 16 dp on the outer corners of the first and last
     * item, 4 dp where items meet. A single item gets 16 dp all round. For lazy lists that cannot
     * use [ListGroup], pass this to [ListGroupItem] and use `Arrangement.spacedBy(ItemGap)`.
     */

    /** Shape of item [index] of [count] in a list of separate rows (a reorderable lazy list), see [itemShape]. */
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
 * Grouped list, the 1.30.0 replacement for the old settings cards. Since 11 Dec 2026 the group is one
 * `surfaceContainer` card with 16 dp corners (glass over the page background, opaque on the SOLID tier)
 * and its items sit in it with no gaps and no lines. Material3 1.4.0 has no segmented list item, so
 * this builds it from [ListItem] and shapes. Gutter padding is the caller's job.
 */
@Composable
fun ListGroup(
    modifier: Modifier = Modifier,
    /** False when a row holds Arabic: the card then only fades in with its page, it never moves. */
    rise: Boolean = true,
    content: ListGroupScope.() -> Unit,
) {
    val scope = ListGroupScope().apply(content)
    val count = scope.entries.size
    // One card for the whole group, no gaps or lines between rows (owner, 11 Dec 2026): one glass
    // and one shadow to draw instead of one per row. Rows get the shape of their place for the press ripple.
    val container = MaterialTheme.colorScheme.surfaceContainer
    val shape = SquircleShape(ListGroupDefaults.OuterCorner)
    Column(modifier.fillMaxWidth().enterReveal(rise).glassCardSurface(shape, container).background(glassCardContainer(container), shape).padding(vertical = ListGroupDefaults.GroupPadding)) {
        CompositionLocalProvider(LocalInGroupCard provides true) {
            // Each row sits RowInset in from the card's sides with all corners round, so a selected or
            // pressed row reads as a pill inside the card (owner, 11 Dec 2026).
            val rowShape = SquircleShape(ListGroupDefaults.RowCorner)
            scope.entries.forEach { entry ->
                Box(Modifier.padding(horizontal = ListGroupDefaults.RowInset)) { entry(rowShape) }
            }
        }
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
    interactionSource: MutableInteractionSource? = null,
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
    val fill = glassCardContainer(container)
    val glass = Modifier.glassCardSurface(shape, container)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = fill,
            interactionSource = interactionSource,
            modifier = modifier.fillMaxWidth().then(glass).semantics { role = Role.Button },
        ) { row() }
    } else {
        Surface(shape = shape, color = fill, modifier = modifier.fillMaxWidth().then(glass)) { row() }
    }
}
