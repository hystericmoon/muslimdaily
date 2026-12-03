package id.haho.muslimdaily.feature.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.haho.design.component.Badge
import id.haho.design.glass.GlassTonalButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.ui.durationLabel
import id.haho.muslimdaily.core.ui.labelRes
import id.haho.muslimdaily.core.ui.rememberTimeFormatter

/** The prayer's name as shown today: Jumat for Dzuhur on a Friday. */
internal fun PrayerRow.labelRes(): Int = plan?.prayer?.labelRes() ?: slot.labelRes()

/** The labels hide at this font scale: five names no longer fit side by side under the nodes. */
private const val DAYLINE_LABELS_MAX_FONT_SCALE = 1.3f

/** The hero's big time stops growing past this scale: it is display-sized already and would not fit. */
private const val HERO_TIME_MAX_FONT_SCALE = 1.3f

/**
 * The next prayer on the tint of the part of the day: its name and time, the countdown, and the
 * Wasl day line. Kiblat and Masjid stay under it until the tools tab takes them.
 */
@Composable
internal fun NextPrayerHero(data: TodayData, actions: TodayActions, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val next = data.next
    val name = stringResource(next.prayer.labelRes())
    val clock = time.format(next.time, data.zone)
    val countdown = stringResource(R.string.countdown_in, durationLabel(next.remaining))
    val description = stringResource(R.string.today_hero_description, stringResource(R.string.today_next), name, clock, countdown)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = HahoTheme.wasl.tint(data.phase),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp)) {
            // One TalkBack stop for the whole readout; the day line is decoration.
            Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Badge(
                        text = if (next.isTomorrow) "${stringResource(R.string.today_next)} · ${stringResource(R.string.today_tomorrow)}" else stringResource(R.string.today_next),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = R.drawable.ic_schedule,
                    )
                    next.iqamah?.let {
                        Text(
                            stringResource(R.string.today_iqamah, time.format(it, data.zone)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = HahoTheme.spacing.md),
                )
                Text(clock, style = heroTimeStyle())
                val motion = HahoTheme.motion
                AnimatedContent(
                    targetState = countdown,
                    transitionSpec = {
                        (slideInVertically(motion.layout()) { it / 2 } + fadeIn(motion.fade()))
                            .togetherWith(slideOutVertically(motion.layout()) { -it / 2 } + fadeOut(motion.fade()))
                    },
                    label = "countdown",
                ) { text ->
                    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            DayLine(data, Modifier.padding(top = HahoTheme.spacing.lg))
            FlowRow(
                Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                HeroAction(R.drawable.ic_explore, stringResource(R.string.qibla_open), actions.onOpenQibla)
                HeroAction(R.drawable.ic_mosque, stringResource(R.string.mosque_open), actions.onOpenMosques)
            }
        }
    }
}

@Composable
private fun heroTimeStyle(): TextStyle {
    // The time is display-sized already, so its text scaling stops at 1.3: the largest settings
    // would push "15:12" off the card.
    val scale = LocalDensity.current.fontScale
    val capped = scale.coerceAtMost(HERO_TIME_MAX_FONT_SCALE)
    return MaterialTheme.typography.displayLarge.copy(
        fontSize = (64f * capped / scale).sp,
        lineHeight = (68f * capped / scale).sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
}

@Composable
private fun HeroAction(icon: Int, label: String, onClick: () -> Unit) {
    GlassTonalButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = HahoTheme.spacing.md, vertical = HahoTheme.spacing.sm),
    ) {
        Icon(painterResource(icon), null, Modifier.size(textIconSize()))
        Spacer(Modifier.width(HahoTheme.spacing.sm))
        Text(label)
    }
}

/** Where node [i] (or the gold dot, at a fractional [i]) sits across the line, as a share of its width. */
private fun nodeShare(i: Float): Float = (8f + (i + 1f) * (296f / 6f)) / 312f

/**
 * The five prayers as nodes on a line. Passed nodes are filled, the next one is larger, a gold dot
 * shows how far the day has moved between the last prayer and the next. Decoration only: the
 * hero's description carries the facts.
 */
@Composable
private fun DayLine(data: TodayData, modifier: Modifier = Modifier) {
    val line = data.dayLine
    val primary = MaterialTheme.colorScheme.primary
    val tint = HahoTheme.wasl.tint(data.phase)
    val gold = HahoTheme.wasl.gold
    val showLabels = LocalDensity.current.fontScale <= DAYLINE_LABELS_MAX_FONT_SCALE
    Column(modifier.fillMaxWidth().clearAndSetSemantics {}) {
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            val cy = size.height / 2
            val dx = nodeShare(line.position) * size.width
            drawLine(primary.copy(alpha = 0.35f), Offset(0f, cy), Offset(size.width, cy), 2.dp.toPx(), StrokeCap.Round)
            drawLine(primary, Offset(0f, cy), Offset(dx, cy), 2.5.dp.toPx(), StrokeCap.Round)
            repeat(5) { i ->
                val passed = line.allPassed || i < line.nextIndex
                val big = if (line.allPassed) i == 0 else i == line.nextIndex
                val r = (if (big) 6f else 4.5f).dp.toPx()
                val c = Offset(nodeShare(i.toFloat()) * size.width, cy)
                drawCircle(if (passed) primary else tint, r, c)
                drawCircle(primary, r, c, style = Stroke(2.dp.toPx()))
            }
            drawCircle(tint, 7.5.dp.toPx(), Offset(dx, cy))
            drawCircle(gold, 5.5.dp.toPx(), Offset(dx, cy))
        }
        if (showLabels) {
            val nextIndex = if (line.allPassed) -1 else line.nextIndex
            val labels = data.rows.map { stringResource(it.labelRes()) }
            Layout(
                content = {
                    labels.forEachIndexed { i, label ->
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (i == nextIndex) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (i == nextIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.xs),
            ) { measurables, constraints ->
                val width = constraints.maxWidth
                val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
                val height = placeables.maxOfOrNull { it.height } ?: 0
                layout(width, height) {
                    placeables.forEachIndexed { i, p ->
                        val cx = nodeShare(i.toFloat()) * width
                        p.placeRelative((cx - p.width / 2f).toInt().coerceIn(0, (width - p.width).coerceAtLeast(0)), 0)
                    }
                }
            }
        }
    }
}
