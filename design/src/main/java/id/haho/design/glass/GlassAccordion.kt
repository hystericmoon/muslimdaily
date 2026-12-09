package id.haho.design.glass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.haho.design.R
import id.haho.design.theme.HahoTheme

/** One fold-out tile: a [title] that stays visible and a [body] that opens under it. */
data class GlassAccordionItem(val title: String, val body: String)

private val TileCorner = 18.dp
private val TileGap = 8.dp
private val OpenExtraGap = 2.dp // an open tile keeps 10 dp (8 + 2) from its neighbours
private val AnswerEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Glass fold-out list, "tiles" variant of the Glass library accordion. Each tile is one glass card
 * ([GlassCard]: SOLID tier stays opaque); several tiles may be open at once. The open set survives
 * rotation and process death. [initiallyOpen] holds the indexes open at first composition.
 *
 * Motion: open height spring (stiffness 300, damping ratio 0.58), answer fades in 0.3 s, chevron
 * turns 180 deg in 200 ms. With reduced motion the tile just opens.
 */
@Composable
fun GlassAccordion(
    items: List<GlassAccordionItem>,
    modifier: Modifier = Modifier,
    initiallyOpen: Set<Int> = emptySet(),
) {
    var open by rememberSaveable { mutableStateOf(ArrayList(initiallyOpen)) }
    GlassAccordion(
        items = items,
        expanded = open.toSet(),
        onToggle = { index -> open = ArrayList(if (index in open) open - index else open + index) },
        modifier = modifier,
    )
}

/** Hoisted variant: the caller owns the [expanded] set and flips an index in [onToggle]. */
@Composable
fun GlassAccordion(
    items: List<GlassAccordionItem>,
    expanded: Set<Int>,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TileGap)) {
        items.forEachIndexed { index, item ->
            GlassAccordionTile(item, open = index in expanded, onToggle = { onToggle(index) })
        }
    }
}

@Composable
private fun GlassAccordionTile(item: GlassAccordionItem, open: Boolean, onToggle: () -> Unit) {
    val reduced = HahoTheme.motion.reduced
    val gap by animateDpAsState(if (open) OpenExtraGap else 0.dp, if (reduced) snap0() else tween(200), label = "gap")
    val turn by animateFloatAsState(if (open) 180f else 0f, if (reduced) snap0() else tween(200), label = "chevron")
    val state = stringResource(if (open) R.string.haho_glass_expanded else R.string.haho_glass_collapsed)
    val spring = spring<androidx.compose.ui.unit.IntSize>(dampingRatio = 0.58f, stiffness = 300f)
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = gap),
        shape = RoundedCornerShape(TileCorner),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics { heading(); stateDescription = state }
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    item.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Image(
                    painterResource(R.drawable.haho_ic_chevron_right),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp).alpha(0.6f).graphicsLayer { rotationZ = 90f + turn },
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                )
            }
            AnimatedVisibility(
                visible = open,
                enter = if (reduced) EnterTransition.None else
                    expandVertically(spring, expandFrom = Alignment.Top) + fadeIn(tween(300, easing = AnswerEase)),
                exit = if (reduced) ExitTransition.None else
                    shrinkVertically(spring, shrinkTowards = Alignment.Top) + fadeOut(tween(150)),
            ) {
                Text(
                    item.body,
                    style = HahoTheme.reading.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                )
            }
        }
    }
}

private fun <T> snap0() = androidx.compose.animation.core.snap<T>()
