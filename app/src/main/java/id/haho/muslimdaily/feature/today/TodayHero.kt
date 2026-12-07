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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import id.haho.design.glass.GlassCard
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
 * The next prayer on one opaque card: a small "Berikutnya" label, its name and time, the countdown
 * (plain text, it isn't tappable) and the five-prayer dot timeline.
 */
@Composable
internal fun NextPrayerHero(data: TodayData, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val next = data.next
    val name = stringResource(next.prayer.labelRes())
    val clock = time.format(next.time, data.zone)
    val countdown = stringResource(R.string.countdown_in, durationLabel(next.remaining))
    val description = stringResource(R.string.today_hero_description, stringResource(R.string.today_next), name, clock, countdown)
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp)) {
            // One TalkBack stop for the whole readout; the dot timeline is decoration.
            Column(Modifier.clearAndSetSemantics { contentDescription = description }) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (next.isTomorrow) "${stringResource(R.string.today_next)} · ${stringResource(R.string.today_tomorrow)}" else stringResource(R.string.today_next),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    next.iqamah?.let {
                        Text(
                            stringResource(R.string.today_iqamah, time.format(it, data.zone)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = HahoTheme.spacing.sm),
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
                    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            DayDots(data, Modifier.padding(top = HahoTheme.spacing.lg))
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

/** Where dot [i] sits across the line, as a share of its width. */
private fun nodeShare(i: Float): Float = (8f + (i + 1f) * (296f / 6f)) / 312f

/**
 * The five prayers as dots on a thin line: passed dots filled, the next one larger and filled in
 * `tertiary` with its name in bold (shape and weight say "now", colour is secondary), the rest
 * outlined. Decoration only: the card's description carries the facts.
 */
@Composable
private fun DayDots(data: TodayData, modifier: Modifier = Modifier) {
    val line = data.dayLine
    val colors = MaterialTheme.colorScheme
    val past = colors.onSurfaceVariant
    val now = colors.tertiary
    val ground = colors.surfaceContainerLow
    val rule = colors.outlineVariant
    val showLabels = LocalDensity.current.fontScale <= DAYLINE_LABELS_MAX_FONT_SCALE
    Column(modifier.fillMaxWidth().clearAndSetSemantics {}) {
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            val cy = size.height / 2
            drawLine(rule, Offset(nodeShare(0f) * size.width, cy), Offset(nodeShare(4f) * size.width, cy), 1.dp.toPx(), StrokeCap.Round)
            repeat(5) { i ->
                val passed = line.allPassed || i < line.nextIndex
                val isNext = i == line.nextIndex
                val c = Offset(nodeShare(i.toFloat()) * size.width, cy)
                when {
                    isNext -> drawCircle(now, 7.dp.toPx(), c)
                    passed -> drawCircle(past, 4.5.dp.toPx(), c)
                    else -> {
                        drawCircle(ground, 4.5.dp.toPx(), c)
                        drawCircle(past, 4.5.dp.toPx(), c, style = Stroke(1.5.dp.toPx()))
                    }
                }
            }
        }
        if (showLabels) {
            val nextIndex = line.nextIndex
            val labels = data.rows.map { stringResource(it.labelRes()) }
            Layout(
                content = {
                    labels.forEachIndexed { i, label ->
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (i == nextIndex) FontWeight.Bold else FontWeight.Normal,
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
