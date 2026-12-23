package id.haho.muslimdaily.feature.salat

import id.haho.design.glass.enterReveal
import androidx.annotation.DrawableRes
import id.haho.design.glass.pressScale
import id.haho.design.glass.glassButtonSurface
import id.haho.design.glass.GlassButtonKind
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.haho.design.glass.cardGlassActive
import id.haho.design.glass.glassCardSurface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalResources
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.domain.fasting.FastKind
import id.haho.muslimdaily.feature.fasting.labelRes
import id.haho.muslimdaily.feature.today.TodayActions
import java.time.format.DateTimeFormatter

/** Share of the 2x2 grid's height that must scroll away before the compact row is fully shown. */
internal const val COLLAPSE_RANGE_SHARE = 0.7f

/**
 * How far the tool grid has collapsed, 0 (2x2, at the very top) to 1 (one row of icons).
 * Driven by the list's scroll position: [firstIndex] and [offsetPx] are the first visible item's,
 * [rangePx] is the scroll distance over which the change happens.
 */
internal fun collapseProgress(firstIndex: Int, offsetPx: Int, rangePx: Float): Float = when {
    firstIndex > 0 -> 1f
    rangePx <= 0f -> 0f
    else -> (offsetPx / rangePx).coerceIn(0f, 1f)
}

/** One prayer tool: its icon, name and a line of status. */
internal class SalatTool(
    @DrawableRes val icon: Int,
    val label: String,
    val status: String,
    val onClick: () -> Unit,
)

@Composable
internal fun salatTools(tiles: SalatTiles?, actions: TodayActions): List<SalatTool> {
    val month = tiles?.let { DateTimeFormatter.ofPattern("LLLL yyyy", AppLocale).format(it.today) }.orEmpty()
    val res = LocalResources.current
    val fastStatus = when {
        tiles == null -> ""
        tiles.tomorrowFasts.isEmpty() -> stringResource(R.string.fasting_none)
        else -> stringResource(R.string.salat_fasting_tomorrow, tiles.tomorrowFasts.joinToString(", ") { res.getString(it.labelRes()) })
    }
    val qibla = tiles?.qiblaBearing?.let { stringResource(R.string.salat_qibla_status, it) } ?: stringResource(R.string.qibla_title)
    return listOf(
        SalatTool(R.drawable.ic_schedule, stringResource(R.string.timetable_open), month, actions.onOpenTimetable),
        SalatTool(R.drawable.ic_explore, stringResource(R.string.qibla_open), qibla, actions.onOpenQibla),
        SalatTool(R.drawable.ic_mosque, stringResource(R.string.mosque_open), stringResource(R.string.salat_mosque_status), actions.onOpenMosques),
        SalatTool(R.drawable.ic_calendar_month, stringResource(R.string.fasting_open), fastStatus, actions.onOpenFasting),
    )
}

/** The 2x2 grid of prayer tools at the top of the list. */
@Composable
internal fun ToolGrid(tools: List<SalatTool>, modifier: Modifier = Modifier) {
    val gap = HahoTheme.spacing.sm
    Column(
        modifier.padding(start = HahoTheme.dimens.screenGutter, end = HahoTheme.dimens.screenGutter, top = HahoTheme.spacing.sm, bottom = HahoTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        tools.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                pair.forEach { SalatTile(it, Modifier.weight(1f).fillMaxHeight().enterReveal()) }
            }
        }
    }
}

/** The same four tools as one row of icons (48 dp targets); the label stays as the description. */
@Composable
internal fun ToolRow(tools: List<SalatTool>, enabled: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
    ) {
        tools.forEach { tool ->
            val description = if (tool.status.isEmpty()) tool.label else "${tool.label}, ${tool.status}"
            val source = remember { MutableInteractionSource() }
            val shape = MaterialTheme.shapes.medium
            // An icon-only action: glass like every button.
            Box(
                Modifier
                    .weight(1f)
                    .height(HahoTheme.dimens.minTouchTarget)
                    .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = description }
                    .pressScale(source)
                    .glassButtonSurface(shape, GlassButtonKind.Tonal, enabled)
                    .clip(shape)
                    .clickable(interactionSource = source, indication = ripple(), enabled = enabled, role = Role.Button, onClick = tool.onClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(tool.icon), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One tool: icon, name and a line of status, on an outlined card. A single button for TalkBack. */
@Composable
private fun SalatTile(tool: SalatTool, modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.surfaceContainerLow
    val glass = cardGlassActive()
    OutlinedCard(
        onClick = tool.onClick,
        modifier = modifier.heightIn(min = HahoTheme.dimens.minTouchTarget).glassCardSurface(CardDefaults.outlinedShape, tint).semantics(mergeDescendants = true) { role = Role.Button },
        colors = if (glass) CardDefaults.outlinedCardColors(containerColor = Color.Transparent) else CardDefaults.outlinedCardColors(),
        border = if (glass) androidx.compose.foundation.BorderStroke(0.dp, Color.Transparent) else CardDefaults.outlinedCardBorder(),
    ) {
        Column(Modifier.fillMaxSize().padding(HahoTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            Icon(painterResource(tool.icon), null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(tool.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (tool.status.isNotEmpty()) {
                    Text(tool.status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
