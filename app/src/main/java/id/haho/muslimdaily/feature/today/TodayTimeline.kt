package id.haho.muslimdaily.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.haho.design.component.Badge
import id.haho.design.component.isLargeFontScale
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamCheckRow
import id.haho.muslimdaily.core.model.PrayerTimeSlot
import id.haho.muslimdaily.core.ui.durationLabel
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
import id.haho.muslimdaily.data.checklist.ChecklistRepository
import id.haho.muslimdaily.domain.prayer.TimeWindow
import id.haho.muslimdaily.domain.prayer.WindowType
import java.time.Duration
import java.time.Instant

/** The dark text on Wasl gold: the "now" tag, in both themes. */
private val OnGold = Color(0xFF241A00)

/** The rail's line sits this far from the timeline's left edge; nodes are centred on it. */
private val RailX = 26.dp
private val NodeColumn = 52.dp

private sealed interface TlItem {
    val at: Instant
    /** Orders items that share a minute: the prayer first, then what starts with it. */
    val rank: Int

    data class LastThird(override val at: Instant, val end: Instant) : TlItem { override val rank = 0 }
    data class Prayer(override val at: Instant, val row: PrayerRow) : TlItem { override val rank = 1 }
    data class Forbidden(override val at: Instant, val window: TimeWindow) : TlItem { override val rank = 2 }
    data class Sunrise(override val at: Instant) : TlItem { override val rank = 3 }
    data class Duha(override val at: Instant, val window: TimeWindow) : TlItem { override val rank = 4 }
}

private fun timelineItems(data: TodayData): List<TlItem> = buildList {
    data.lastThird?.let { add(TlItem.LastThird(it.start, it.end)) }
    data.rows.forEach { add(TlItem.Prayer(it.time, it)) }
    data.windows.filter { it.type.isProhibited }.forEach { add(TlItem.Forbidden(it.start, it)) }
    add(TlItem.Sunrise(data.sunrise))
    data.windows.firstOrNull { it.type == WindowType.DUHA }?.let { add(TlItem.Duha(it.start, it)) }
}.sortedWith(compareBy({ it.at }, { it.rank }))

/** "Jadwal hari ini": the rail with the five prayers, the times between them and today's forbidden stretches. */
@Composable
internal fun TodayTimeline(
    data: TodayData,
    onOpenPrayer: (PrayerTimeSlot) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val items = timelineItems(data)
    Column(
        modifier
            .fillMaxWidth()
            .drawBehind {
                // One rail behind all the nodes, from the first node to the last.
                drawLine(primary.copy(alpha = 0.9f), Offset(RailX.toPx(), 24.dp.toPx()), Offset(RailX.toPx(), size.height - 28.dp.toPx()), 2.dp.toPx())
            },
    ) {
        items.forEach { item ->
            when (item) {
                is TlItem.Prayer -> PrayerLine(item.row, data, onOpenPrayer)
                is TlItem.LastThird -> MinorLine(NodeKind.Minor) {
                    val time = rememberTimeFormatter()
                    SoftStrip(
                        icon = R.drawable.ic_dark_mode,
                        title = stringResource(R.string.today_last_third),
                        trailing = stringResource(R.string.window_range, time.format(item.at, data.zone), time.format(item.end, data.zone)),
                    )
                }
                is TlItem.Forbidden -> MinorLine(NodeKind.Minor) {
                    val time = rememberTimeFormatter()
                    HatchStrip(
                        title = "${stringResource(R.string.today_prohibited_title)} · ${stringResource(item.window.type.labelRes())}",
                        trailing = stringResource(R.string.window_range, time.format(item.window.start, data.zone), time.format(item.window.end, data.zone)),
                    )
                }
                is TlItem.Sunrise -> MinorLine(NodeKind.Minor) {
                    val time = rememberTimeFormatter()
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(start = HahoTheme.spacing.md, end = HahoTheme.spacing.sm, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                    ) {
                        Icon(painterResource(R.drawable.ic_wb_sunny), null, Modifier.size(textIconSize()), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.prayer_sunrise), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(time.format(item.at, data.zone), style = MaterialTheme.typography.titleSmall)
                    }
                }
                is TlItem.Duha -> MinorLine(NodeKind.Minor) {
                    val time = rememberTimeFormatter()
                    val range = stringResource(R.string.window_range, time.format(item.window.start, data.zone), time.format(item.window.end, data.zone))
                    // The check shows only while Dhuha's time is running, as it did in the old list.
                    if (data.duha != null) {
                        val checked = ChecklistRepository.DUHA in data.checked
                        SoftStrip(
                            icon = R.drawable.ic_wb_sunny,
                            title = stringResource(R.string.duha_title),
                            trailing = range,
                            checked = checked,
                            onCheckedChange = { onToggle(ChecklistRepository.DUHA, it) },
                        )
                    } else {
                        SoftStrip(icon = R.drawable.ic_wb_sunny, title = stringResource(R.string.duha_title), trailing = range)
                    }
                }
            }
        }
    }
}

@androidx.annotation.StringRes
private fun WindowType.labelRes(): Int = when (this) {
    WindowType.PROHIBITED_AFTER_FAJR -> R.string.prohibited_after_fajr_short
    WindowType.PROHIBITED_ZAWAL -> R.string.prohibited_zawal_short
    else -> R.string.prohibited_after_asr_short
}

private enum class NodeKind { Minor, Passed, Upcoming, Current }

/** A row on the rail: the node on the left, centred on the row, and the content beside it. */
@Composable
private fun TimelineRow(kind: NodeKind, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val page = MaterialTheme.colorScheme.background
    val gold = HahoTheme.wasl.gold
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(end = HahoTheme.spacing.sm)) {
        Box(Modifier.width(NodeColumn).fillMaxHeight(), contentAlignment = Alignment.Center) {
            when (kind) {
                NodeKind.Minor -> Box(Modifier.size(8.dp).background(primary, CircleShape))
                NodeKind.Passed -> Box(Modifier.size(14.dp).background(primary, CircleShape))
                NodeKind.Upcoming -> Box(Modifier.size(14.dp).background(page, CircleShape).border(2.dp, primary, CircleShape))
                NodeKind.Current -> Box(
                    Modifier.size(26.dp).background(page, CircleShape).border(1.5.dp, gold, CircleShape).padding(3.dp).background(gold, CircleShape),
                )
            }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun MinorLine(kind: NodeKind, content: @Composable () -> Unit) = TimelineRow(kind) { content() }

@Composable
private fun PrayerLine(row: PrayerRow, data: TodayData, onOpenPrayer: (PrayerTimeSlot) -> Unit) {
    val time = rememberTimeFormatter()
    val name = stringResource(row.labelRes())
    val fardDone = row.plan?.let { ChecklistRepository.fardKey(it.prayer.name) in data.checked } == true
    val passed = !row.time.isAfter(data.now)
    val kind = when {
        row.isCurrent -> NodeKind.Current
        passed || fardDone -> NodeKind.Passed
        else -> NodeKind.Upcoming
    }
    val highlighted = row.isCurrent || row.isNext
    val doneLabel = stringResource(R.string.check_state_done)
    val stacked = isLargeFontScale()
    TimelineRow(kind) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (highlighted) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
            border = if (highlighted) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier.padding(vertical = 3.dp).fillMaxWidth(),
        ) {
            Row(
                Modifier
                    .clickable(onClickLabel = stringResource(R.string.today_open_prayer_sheet, name), role = Role.Button) { onOpenPrayer(row.slot) }
                    .semantics { if (fardDone) stateDescription = doneLabel }
                    .heightIn(min = HahoTheme.dimens.largeTouchTarget)
                    .padding(start = HahoTheme.spacing.md, end = HahoTheme.spacing.md, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                Column(Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (row.isCurrent) {
                            Badge(stringResource(R.string.today_now_badge), container = HahoTheme.wasl.gold, content = OnGold)
                        }
                        if (row.isNext) {
                            Badge(
                                stringResource(R.string.today_next),
                                container = MaterialTheme.colorScheme.primaryContainer,
                                content = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    PrayerMeta(row, data)
                    if (stacked) Text(time.format(row.time, data.zone), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (!stacked) Text(time.format(row.time, data.zone), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Iqamah, the rawatib in short, and when the time ends: small lines under the name. */
@Composable
private fun PrayerMeta(row: PrayerRow, data: TodayData) {
    val time = rememberTimeFormatter()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.bodySmall
    row.iqamah?.let { Text(stringResource(R.string.today_iqamah, time.format(it, data.zone)), style = style, color = muted) }
    val plan = row.plan
    if (plan != null) {
        val parts = buildList {
            plan.before.forEach { line -> line.primary.rakah?.let { add(rawatibShort(stringResource(R.string.rawatib_before), it)) } }
            plan.after.forEach { line -> line.primary.rakah?.let { add(rawatibShort(stringResource(R.string.rawatib_after), it)) } }
        }
        if (parts.isNotEmpty()) {
            Text(parts.joinToString(" · "), style = style, color = muted)
        } else if (data.travelMode && row.slot in setOf(PrayerTimeSlot.DHUHR, PrayerTimeSlot.MAGHRIB, PrayerTimeSlot.ISHA)) {
            Text(stringResource(R.string.today_rawatib_hidden_travel), style = style, color = muted)
        }
    }
    when (row.slot) {
        PrayerTimeSlot.FAJR -> Text(stringResource(R.string.today_fajr_ends, time.format(data.sunrise, data.zone)), style = style, color = muted)
        PrayerTimeSlot.ISHA -> {
            // Three ends, side by side and unranked; while Isya runs the nearest carries its countdown.
            val limits = listOf(
                R.string.today_isha_ends_third to data.ishaEnds.thirdOfNight,
                R.string.today_isha_ends_middle to data.ishaEnds.midnight,
                R.string.today_isha_ends_fajr to data.ishaEnds.fajr,
            )
            val nearest = if (row.isCurrent) limits.firstOrNull { it.second.isAfter(data.now) }?.second else null
            limits.forEach { (res, at) ->
                val formatted = time.format(at, data.zone)
                if (row.isCurrent && !at.isAfter(data.now)) {
                    Text(stringResource(R.string.today_isha_ended, formatted), style = style, color = muted)
                } else {
                    Text(stringResource(res, formatted), style = style, color = muted)
                    if (at == nearest) {
                        Text(
                            stringResource(R.string.countdown_in, durationLabel(Duration.between(data.now, at))),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        else -> Unit
    }
}

private fun rawatibShort(label: String, rakah: Int): String = "$label $rakah"

/** Forbidden time: warm diagonal hatching in the warning colours, with its label in words. */
@Composable
internal fun HatchStrip(title: String, trailing: String?, modifier: Modifier = Modifier, end: @Composable () -> Unit = {}) {
    val wasl = HahoTheme.wasl
    val stripe = lerp(wasl.warnContainer, wasl.warnLine, 0.45f)
    val stacked = isLargeFontScale()
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .padding(vertical = 4.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(wasl.warnContainer)
            .drawBehind {
                val step = 14.dp.toPx()
                val w = size.width
                val h = size.height
                clipRect {
                    var x = -h
                    while (x < w) {
                        drawLine(stripe, Offset(x, h), Offset(x + h, 0f), strokeWidth = 7.dp.toPx() * 0.7f)
                        x += step
                    }
                }
            }
            .border(1.dp, wasl.warnLine, shape)
            .padding(horizontal = HahoTheme.spacing.md, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
    ) {
        Icon(painterResource(R.drawable.ic_block), null, Modifier.size(textIconSize()), tint = wasl.onWarnContainer)
        // At large text the time goes under the label, so the label keeps the whole width.
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = wasl.onWarnContainer)
            if (stacked) trailing?.let { Text(it, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = wasl.onWarnContainer) }
        }
        if (!stacked) trailing?.let { Text(it, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = wasl.onWarnContainer) }
        end()
    }
}

/** A quiet tinted strip for a window that is not a prayer: the last third of the night, Dhuha. */
@Composable
private fun SoftStrip(
    icon: Int,
    title: String,
    trailing: String,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val stacked = isLargeFontScale()
    // Row when it fits, a column at large text: a FlowRow here is mis-measured by the timeline's intrinsic-height rows.
    val content: @Composable (Modifier) -> Unit = { m ->
        if (stacked) {
            Column(m, verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs)) {
                Row(horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(icon), null, Modifier.size(textIconSize()))
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                }
                Text(trailing, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        } else {
            Row(m, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), null, Modifier.size(textIconSize()))
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Text(trailing, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth(),
    ) {
        if (checked != null && onCheckedChange != null) {
            AdwamCheckRow(
                checked = checked,
                onCheckedChange = onCheckedChange,
                minHeight = HahoTheme.dimens.minTouchTarget,
                modifier = Modifier.padding(start = HahoTheme.spacing.md, end = HahoTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) { content(Modifier.weight(1f).padding(vertical = 9.dp)) }
        } else {
            content(Modifier.padding(horizontal = HahoTheme.spacing.md, vertical = 9.dp).semantics(mergeDescendants = true) {})
        }
    }
}

/** Under the hero while a forbidden time runs: the hatched strip. */
@Composable
internal fun ProhibitedNowStrip(data: TodayData, modifier: Modifier = Modifier) {
    val window = data.prohibited.firstOrNull() ?: return
    val time = rememberTimeFormatter()
    val title = stringResource(R.string.today_prohibited_title)
    Column(modifier) {
        HatchStrip(
            title = "${stringResource(R.string.widget_now_prohibited_until, time.format(window.end, data.zone))} · ${stringResource(window.type.labelRes())}",
            trailing = null,
            end = { NoteInfoButton(title, stringResource(R.string.note_prohibited_cause)) },
        )
    }
}

/** The last third of the night, while it is running and no adhkar window is: a quiet card under the hero. */
@Composable
internal fun LastThirdNowCard(data: TodayData, modifier: Modifier = Modifier) {
    val third = data.lastThird ?: return
    if (data.now.isBefore(third.start) || !data.now.isBefore(third.end)) return
    val time = rememberTimeFormatter()
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(HahoTheme.spacing.lg).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(HahoTheme.dimens.minTouchTarget)) {
                Icon(painterResource(R.drawable.ic_dark_mode), null, Modifier.padding(HahoTheme.spacing.md))
            }
            Column {
                Text(stringResource(R.string.today_last_third), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.window_range, time.format(third.start, data.zone), time.format(third.end, data.zone)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
