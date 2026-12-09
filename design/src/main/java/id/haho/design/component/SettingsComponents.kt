package id.haho.design.component

import id.haho.design.glass.glassIconWell
import id.haho.design.glass.GlassRadio
import id.haho.design.glass.glassSegmentedColors
import id.haho.design.theme.SquircleShape
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import id.haho.design.glass.GlassTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import id.haho.design.glass.LiquidSegmented
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import id.haho.design.glass.GlassSwitch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.haho.design.R
import id.haho.design.glass.cardGlassActive
import id.haho.design.glass.glassCardContainer
import id.haho.design.glass.glassCardSurface
import id.haho.design.theme.HahoTheme

/** The flat card itself, for lists that are not a titled group (search results). */
@Composable
fun SettingsListCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = SquircleShape(20.dp)
    val container = MaterialTheme.colorScheme.surfaceContainerLow
    val glass = cardGlassActive()
    Surface(
        shape = shape,
        color = glassCardContainer(container),
        // Glass draws its own rim.
        border = if (glass) null else BorderStroke(HahoTheme.dimens.divider, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.glassCardSurface(shape, container),
    ) { DividedColumn(content) }
}

/** Stacks its children and draws a hairline between consecutive ones. */
@Composable
private fun DividedColumn(content: @Composable () -> Unit) {
    val color = MaterialTheme.colorScheme.outlineVariant
    val thickness = with(LocalDensity.current) { HahoTheme.dimens.divider.roundToPx().coerceAtLeast(1) }
    var dividerYs by remember { mutableStateOf(emptyList<Int>()) }
    Layout(
        content = content,
        modifier = Modifier.drawBehind {
            dividerYs.forEach { y -> drawRect(color, topLeft = Offset(0f, y.toFloat()), size = Size(size.width, thickness.toFloat())) }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }.filter { it.height > 0 }
        val width = placeables.maxOfOrNull { it.width }?.coerceAtLeast(constraints.minWidth) ?: constraints.minWidth
        val ys = ArrayList<Int>()
        var y = 0
        placeables.forEachIndexed { i, p ->
            if (i > 0) { ys += y; y += thickness }
            y += p.height
        }
        layout(width, y.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            if (ys != dividerYs) dividerYs = ys
            var top = 0
            placeables.forEachIndexed { i, p ->
                if (i > 0) top += thickness
                p.placeRelative(0, top)
                top += p.height
            }
        }
    }
}

/** Small-caps caption above a group of rows (Wasl). Marked as a heading for TalkBack. */
@Composable
private fun GroupCaption(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.06.em),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = HahoTheme.dimens.screenGutter + HahoTheme.spacing.xs,
                end = HahoTheme.dimens.screenGutter,
                top = HahoTheme.spacing.xl,
                bottom = HahoTheme.spacing.sm,
            )
            .semantics { heading() },
    )
}

/** A row icon in a tinted circle; decorative (the row's title names it). */
@Composable
private fun IconBadge(@DrawableRes icon: Int) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(glassIconWell(MaterialTheme.colorScheme)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(HahoTheme.dimens.icon))
    }
}

/**
 * A list row (settings, pickers, menus) with Material's list-item sizes, except that the leading and trailing parts stay
 * centred however many lines the summary wraps to (Material's ListItem moves them to the top at
 * three lines, which breaks the column of icons down a group).
 */
@Composable
fun ListRow(
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    caption: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (supporting == null) OneLineHeight else TwoLineHeight)
            .padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.lg),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
            leading?.invoke()
        }
        Column(Modifier.weight(1f)) {
            Text(headline, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            caption?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            supporting?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
            trailing?.invoke()
        }
    }
}

/** List-row heights: 56dp for one line, 64dp with a summary. */
private val OneLineHeight = 56.dp
private val TwoLineHeight = 64.dp

@Composable
fun NavigationRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    caption: String? = null,
) {
    ListRow(
        headline = title,
        supporting = summary,
        caption = caption,
        leading = icon?.let { { IconBadge(it) } },
        trailing = { Icon(painterResource(R.drawable.haho_ic_chevron_right), null) },
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    )
}

/** A read-only row: no chevron, no click, read by TalkBack as plain text. */
@Composable
fun InfoRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
) {
    ListRow(
        headline = title,
        supporting = summary,
        leading = icon?.let { { IconBadge(it) } },
        modifier = modifier.semantics(mergeDescendants = true) {},
    )
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    caption: String? = null,
) {
    // The row is the toggle; the glass knob swells while the row is held.
    val pressSource = remember { MutableInteractionSource() }
    ListRow(
        headline = title,
        supporting = summary,
        caption = caption,
        leading = icon?.let { { IconBadge(it) } },
        trailing = { GlassSwitch(checked = checked, onCheckedChange = null, enabled = enabled, interactionSource = pressSource) },
        modifier = modifier.toggleable(
            value = checked, enabled = enabled, role = Role.Switch,
            interactionSource = pressSource, indication = LocalIndication.current, onValueChange = onCheckedChange,
        ),
    )
}

/** A radio list; the whole row is the target and the group is announced as one. */
@Composable
fun <T> RadioGroup(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    description: (@Composable (T) -> String?)? = null,
) {
    Column(modifier.selectableGroup()) {
        options.forEachIndexed { i, option ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val press = remember { MutableInteractionSource() }
            ListRow(
                headline = label(option),
                supporting = description?.invoke(option),
                leading = { GlassRadio(selected = option == selected, onClick = null, interactionSource = press) },
                modifier = Modifier.selectable(
                    selected = option == selected, role = Role.RadioButton, interactionSource = press,
                    indication = LocalIndication.current, onClick = { onSelect(option) },
                ),
            )
        }
    }
}

/**
 * A labelled −/+ stepper. TalkBack reads the label and value, and each button names its effect.
 */
@Composable
fun StepperRow(
    title: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    decrementDescription: String = stringResource(R.string.haho_action_decrease),
    incrementDescription: String = stringResource(R.string.haho_action_increase),
    summary: String? = null,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
) {
    val labels: @Composable (Modifier) -> Unit = { m ->
        Column(m.semantics(mergeDescendants = true) {}) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
    val controls: @Composable () -> Unit = {
        StepperControls(title, valueText, onDecrement, onIncrement, decrementDescription, incrementDescription, canDecrement, canIncrement)
    }
    val padded = modifier
        .fillMaxWidth()
        .heightIn(min = HahoTheme.dimens.largeTouchTarget)
        .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.xs)
    // At large font scales the label gets the full width and the controls move below it.
    if (isLargeFontScale()) {
        Column(padded, verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
            labels(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { controls() }
        }
    } else {
        Row(padded, verticalAlignment = Alignment.CenterVertically) {
            labels(Modifier.weight(1f))
            controls()
        }
    }
}

@Composable
private fun StepperControls(
    title: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    decrementDescription: String,
    incrementDescription: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
) {
    run {
        GlassTonalIconButton(onClick = onDecrement, enabled = canDecrement) {
            Icon(painterResource(R.drawable.haho_ic_remove), decrementDescription)
        }
        Text(
            valueText,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = HahoTheme.spacing.xxxl + HahoTheme.spacing.lg)
                .padding(horizontal = HahoTheme.spacing.xs)
                .semantics {
                    contentDescription = "$title: $valueText"
                    liveRegion = LiveRegionMode.Polite
                },
        )
        GlassTonalIconButton(onClick = onIncrement, enabled = canIncrement) {
            Icon(painterResource(R.drawable.haho_ic_add), incrementDescription)
        }
    }
}

@Composable
fun <T> SegmentedRow(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    summary: String? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.clearAndSetSemantics { })
        summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (isLargeFontScale()) {
            // Segments would truncate their labels at large font scales; a radio list never does.
            Column(Modifier.selectableGroup()) {
                options.forEach { option ->
                    val text = label(option)
                    val press = remember { MutableInteractionSource() }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = HahoTheme.dimens.minTouchTarget)
                            .selectable(
                                selected = option == selected, role = Role.RadioButton, interactionSource = press,
                                indication = LocalIndication.current, onClick = { onSelect(option) },
                            )
                            .semantics { contentDescription = "$title: $text" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassRadio(selected = option == selected, onClick = null, interactionSource = press)
                        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = HahoTheme.spacing.sm).clearAndSetSemantics {})
                    }
                }
            }
            return@Column
        }
        val texts = options.map { label(it) }
        LiquidSegmented(
            options = options,
            selected = selected,
            onSelect = onSelect,
            label = { texts[options.indexOf(it)] },
            describe = { "$title: ${texts[options.indexOf(it)]}" },
        )
    }
}
