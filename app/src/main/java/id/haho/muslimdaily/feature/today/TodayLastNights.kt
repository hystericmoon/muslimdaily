package id.haho.muslimdaily.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.haho.design.glass.GlassCard
import id.haho.design.glass.GlassTonalButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.ui.rememberTimeFormatter
import id.haho.muslimdaily.domain.ramadan.LastNights

/**
 * Which of the last ten nights it is, with the ten as a strip. [showLastThird] adds the time the
 * last third of the night starts, for when Today does not show it elsewhere.
 */
@Composable
internal fun LastNightsCard(r: RamadanCard, night: Int, data: TodayData, showLastThird: Boolean, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    GlassCard(modifier.fillMaxWidth()) {
        // Read as one: the strip is silent, so what is left is a short sentence.
        Column(
            Modifier.semantics(mergeDescendants = true) { heading() }.padding(HahoTheme.dimens.cardPadding),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.last_nights_label), style = MaterialTheme.typography.labelLarge, color = muted)
                Text(stringResource(R.string.last_nights_night, night), style = MaterialTheme.typography.headlineMedium)
                if (LastNights.odd(night)) Text(stringResource(R.string.last_nights_odd), style = MaterialTheme.typography.titleMedium)
                if (r.estimated) Text(stringResource(R.string.last_nights_estimated), style = MaterialTheme.typography.bodyMedium, color = muted)
            }
            NightStrip(night, r.length)
            val lastThird = data.lastThird
            if (showLastThird && lastThird != null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.today_last_third), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(time.format(lastThird.start, data.zone), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/**
 * Nights 21 to 30, five to a row: tonight is filled, odd nights are outlined. A picture only; the
 * card's text says the same. [length] is null while the start of Shawwal is not announced, and
 * the 30th then carries a question mark.
 */
@Composable
private fun NightStrip(tonight: Int, length: Int?) {
    val last = length ?: LastNights.LAST
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
    ) {
        (LastNights.FIRST..LastNights.LAST).chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                row.forEach { n ->
                    if (n > last) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val label = if (n == LastNights.LAST && length == null) "$n?" else n.toString()
                        NightCell(label, n == tonight, LastNights.odd(n), Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun NightCell(label: String, tonight: Boolean, odd: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val ring = if (odd) Modifier.border(2.dp, colors.tertiary, shape).padding(4.dp) else Modifier
    Box(modifier.heightIn(min = 44.dp).then(ring)) {
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(if (tonight) colors.onSurface else colors.surfaceContainerHighest, RoundedCornerShape(if (odd) 8.dp else 12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (tonight) colors.surface else colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

/** Eid al-Fitr, from the Maghrib before it: its name, sunrise while still ahead, and the way to its topic. */
@Composable
internal fun EidCard(eid: EidDay, data: TodayData, onOpenGuide: () -> Unit, modifier: Modifier = Modifier) {
    val time = rememberTimeFormatter()
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(HahoTheme.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md)) {
            Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }) {
                Text(stringResource(R.string.islamic_eid_fitr), style = MaterialTheme.typography.headlineMedium)
                val line = when {
                    eid.eve -> stringResource(R.string.fasting_tomorrow)
                    eid.sunrise != null -> stringResource(R.string.prayer_sunrise) + " " + time.format(eid.sunrise, data.zone)
                    else -> null
                }
                line?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            }
            GlassTonalButton(onClick = onOpenGuide) {
                Text(stringResource(R.string.eid_guide))
            }
        }
    }
}
