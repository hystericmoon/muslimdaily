package id.haho.muslimdaily.feature.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassCard
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.model.Prayer
import id.haho.muslimdaily.core.ui.AppLocale
import id.haho.muslimdaily.core.ui.durationLabel
import id.haho.muslimdaily.core.ui.hijriLabel
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle

/** The prayer's name as shown today: Jumat for Dzuhur on a Friday. */
internal fun PrayerRow.labelRes(): Int = plan?.prayer?.labelRes() ?: slot.labelRes()

private val IslandPadding = 16.dp

/**
 * Two islands side by side with 8 dp between them, equal in height; one above the other from font
 * scale 1.5, when half a screen no longer fits the big times.
 */
@Composable
internal fun IslandPair(
    modifier: Modifier = Modifier,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    val gap = HahoTheme.spacing.sm
    if (isLargeFontScale()) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(gap)) {
            first(Modifier.weight(1f).fillMaxHeight())
            second(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/**
 * One island: a card with one TalkBack stop whose spoken text is [description] (the texts inside
 * are not read again). With [onClick] the whole island is a button; [emphasized] uses the primary
 * container so the one island that matters most stands out.
 */
@Composable
private fun Island(
    description: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    heading: Boolean = false,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable (muted: Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraLarge
    val contentColor = if (emphasized) colors.onPrimaryContainer else colors.onSurface
    val muted = if (emphasized) colors.onPrimaryContainer else colors.onSurfaceVariant
    GlassCard(
        modifier = modifier,
        shape = shape,
        color = if (emphasized) colors.primaryContainer else colors.surfaceContainerLow,
        contentColor = contentColor,
    ) {
        val tap = if (onClick != null) Modifier.clip(shape).clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else Modifier
        Column(
            Modifier
                .fillMaxSize()
                .then(tap)
                .padding(IslandPadding)
                .clearAndSetSemantics {
                    contentDescription = description
                    if (heading) heading()
                },
        ) { content(muted) }
    }
}

/** The big readout in an island: a time or a date, bold, tabular figures. */
@Composable
private fun bigStyle(): TextStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")

/**
 * A date line that never breaks inside a word: it wraps only at spaces and hyphens, and when a single
 * word is still wider than the island the font steps down until it fits.
 */
@Composable
private fun FitText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    var scale by remember(text, style) { mutableFloatStateOf(1f) }
    Text(
        text,
        modifier,
        color = color,
        style = style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale),
        onTextLayout = { r ->
            val brokeWord = (0 until r.lineCount - 1).any { i ->
                val end = r.getLineEnd(i, visibleEnd = false)
                end in 1..text.length && !text[end - 1].let { it == ' ' || it == '-' }
            }
            if ((brokeWord || r.didOverflowWidth) && scale > 0.55f) scale -= 0.07f
        },
    )
}

/** Left of row 1: the weekday small, the day big, the month and year smaller. The screen's heading, and where focus starts. */
@Composable
internal fun WesternDateIsland(data: TodayData, modifier: Modifier = Modifier) {
    val weekday = data.date.dayOfWeek.getDisplayName(DateTextStyle.FULL, AppLocale)
    val date = DateTimeFormatter.ofPattern("d MMM yyyy", AppLocale).format(data.date)
    val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", AppLocale).format(data.date)
    Island("$weekday, $date", modifier, heading = true) { muted ->
        Text(weekday, style = MaterialTheme.typography.labelLarge, color = muted)
        Text(data.date.dayOfMonth.toString(), style = bigStyle(), modifier = Modifier.padding(top = HahoTheme.spacing.xs))
        FitText(monthYear, MaterialTheme.typography.titleMedium)
    }
}

/** Right of row 1: the Hijri day big, the month under it, the year small. Opens the Islamic calendar. */
@Composable
internal fun HijriDateIsland(data: TodayData, onOpenCalendar: () -> Unit, modifier: Modifier = Modifier) {
    val months = stringArrayResource(R.array.hijri_months)
    val h = data.hijri
    val month = months[(h.month - 1).coerceIn(0, 11)]
    val year = stringResource(R.string.today_hijri_year, h.year)
    Island(hijriLabel(h), modifier, onClickLabel = stringResource(R.string.open_islamic_calendar), onClick = onOpenCalendar) { muted ->
        Text(h.day.toString(), style = bigStyle())
        FitText(month, MaterialTheme.typography.titleMedium)
        Text(year, style = MaterialTheme.typography.labelLarge, color = muted)
    }
}

/**
 * "Sekarang": the running prayer with its start time big and "hingga <end>". With no prayer running
 * it names the period the app knows (Terbit, Dhuha) or the last prayer, whose end has passed.
 */
@Composable
internal fun NowIsland(data: TodayData, modifier: Modifier = Modifier) {
    val period = data.current ?: return
    val time = rememberTimeFormatter()
    val name = stringResource(
        when (period.kind) {
            PeriodKind.SUNRISE -> R.string.prayer_sunrise
            PeriodKind.DUHA -> R.string.duha_title
            PeriodKind.PRAYER -> (period.prayer ?: Prayer.FAJR).labelRes()
        },
    )
    val clock = time.format(period.start, data.zone)
    val end = time.format(period.end, data.zone)
    val ended = !period.end.isAfter(data.now)
    val until = stringResource(if (ended) R.string.today_isha_ended else R.string.today_until, end)
    val title = stringResource(R.string.today_now_badge)
    Island(stringResource(R.string.today_hero_description, title, name, clock, until), modifier) { muted ->
        Text(title, style = MaterialTheme.typography.labelLarge, color = muted)
        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = HahoTheme.spacing.xs))
        Text(clock, style = bigStyle())
        Text(until, style = MaterialTheme.typography.bodyMedium, color = muted)
    }
}

/** "Berikutnya": the next prayer, its time big, the countdown and the iqamah. The emphasized island; opens the Shalat tab. */
@Composable
internal fun NextIsland(data: TodayData, onOpenSchedule: () -> Unit, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val next = data.next
    val name = stringResource(next.prayer.labelRes())
    val clock = time.format(next.time, data.zone)
    val countdown = stringResource(R.string.countdown_in, durationLabel(next.remaining))
    val iqamah = next.iqamah?.let { stringResource(R.string.today_iqamah, time.format(it, data.zone)) }
    val title = if (next.isTomorrow) "${stringResource(R.string.today_next)} · ${stringResource(R.string.today_tomorrow)}" else stringResource(R.string.today_next)
    val spoken = listOfNotNull(countdown, iqamah).joinToString(", ")
    Island(
        stringResource(R.string.today_hero_description, title, name, clock, spoken),
        modifier,
        emphasized = true,
        onClickLabel = stringResource(R.string.today_open_schedule),
        onClick = onOpenSchedule,
    ) { muted ->
        Text(title, style = MaterialTheme.typography.labelLarge, color = muted)
        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = HahoTheme.spacing.xs))
        Text(clock, style = bigStyle())
        val motion = HahoTheme.motion
        AnimatedContent(
            targetState = countdown,
            transitionSpec = {
                (slideInVertically(motion.layout()) { it / 2 } + fadeIn(motion.fade()))
                    .togetherWith(slideOutVertically(motion.layout()) { -it / 2 } + fadeOut(motion.fade()))
            },
            label = "countdown",
        ) { text ->
            Text(text, style = MaterialTheme.typography.bodyMedium, color = muted)
        }
        iqamah?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
    }
}
