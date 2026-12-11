package id.haho.muslimdaily.feature.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.unit.dp
import id.haho.design.glass.GlassTonalIconButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import id.haho.muslimdaily.R
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import id.haho.muslimdaily.core.designsystem.component.WordClampedText
import androidx.compose.ui.text.AnnotatedString
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.model.Dua
import id.haho.design.glass.GlassButton
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.muslimdaily.feature.duas.components.WaslTileShape
import id.haho.design.glass.GlassTonalButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.data.routine.Routine

/**
 * The user's routines: each one starts in run mode like the morning adhkar. Empty, it says what
 * a routine is and offers to make one, so the feature is found where the duas are.
 */
@Composable
fun RoutinesCard(
    routines: List<Routine>,
    onStart: (Routine) -> Unit,
    onEdit: (Routine) -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
    /** Today shows only existing routines, without the explanation or "new". */
    compact: Boolean = false,
) {
    WaslCard(modifier.fillMaxWidth(), shape = WaslTileShape) {
        Column(Modifier.padding(vertical = HahoTheme.spacing.sm)) {
            if (routines.isEmpty()) {
                Column(
                    Modifier.padding(horizontal = HahoTheme.dimens.cardPadding, vertical = HahoTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                ) {
                    Text(stringResource(R.string.routine_empty_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.routine_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    GlassTonalButton(onClick = onNew) {
                        Icon(painterResource(R.drawable.ic_add), null, Modifier.size(HahoTheme.dimens.smallIcon))
                        Spacer(Modifier.width(HahoTheme.spacing.sm))
                        Text(stringResource(R.string.routine_new))
                    }
                }
                return@Column
            }
            routines.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = HahoTheme.dimens.largeTouchTarget)
                        // 20 dp from the card edge on both sides, the same as above and below the button (owner, 9 Dec 2026).
                        .padding(start = HahoTheme.dimens.cardPadding, end = HahoTheme.dimens.cardPadding, top = HahoTheme.spacing.xs, bottom = HahoTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            pluralStringResource(R.plurals.routine_count, r.duaIds.size, r.duaIds.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!compact) {
                        GlassTonalIconButton(onClick = { onEdit(r) }) {
                            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.routine_edit_named, r.name))
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    val startLabelR = stringResource(R.string.routine_start_named, r.name)
                    GlassButton(onClick = { onStart(r) }, enabled = r.duaIds.isNotEmpty(), modifier = Modifier.semantics { contentDescription = startLabelR }) {
                        Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(HahoTheme.dimens.smallIcon))
                        Spacer(Modifier.width(HahoTheme.spacing.xs))
                        Text(stringResource(R.string.action_start))
                    }
                }
            }
            if (!compact) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                androidx.compose.material3.TextButton(onClick = onNew, modifier = Modifier.padding(horizontal = HahoTheme.spacing.sm)) {
                    Icon(painterResource(R.drawable.ic_add), null, Modifier.size(HahoTheme.dimens.smallIcon))
                    Spacer(Modifier.width(HahoTheme.spacing.sm))
                    Text(stringResource(R.string.routine_new))
                }
            }
        }
    }
}

/** How many of a routine's duas its card shows. */
const val ROUTINE_PREVIEW_ROWS = 3

/**
 * One routine on the Duas page: its name, Mulai, and the opening words of its first duas in
 * Arabic and Latin, which is how people recognise a dua they recite.
 */
@Composable
fun RoutineCard(
    routine: Routine,
    previews: Map<String, Dua>,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WaslCard(modifier.fillMaxWidth(), shape = WaslTileShape) {
        Column(Modifier.padding(vertical = HahoTheme.spacing.sm)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = HahoTheme.dimens.largeTouchTarget)
                    // 20 dp from the card edge on both sides, the same as above and below the button (owner, 9 Dec 2026).
                    .padding(start = HahoTheme.dimens.cardPadding, end = HahoTheme.dimens.cardPadding, top = HahoTheme.spacing.xs, bottom = HahoTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(routine.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(
                        pluralStringResource(R.plurals.routine_count, routine.duaIds.size, routine.duaIds.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                GlassTonalIconButton(onClick = onEdit) {
                    Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.routine_edit_named, routine.name))
                }
                Spacer(Modifier.width(8.dp))
                val startLabelRoutine = stringResource(R.string.routine_start_named, routine.name)
                GlassButton(onClick = onStart, enabled = routine.duaIds.isNotEmpty(), modifier = Modifier.semantics { contentDescription = startLabelRoutine }) {
                    Icon(painterResource(R.drawable.ic_play_arrow), null, Modifier.size(HahoTheme.dimens.smallIcon))
                    Spacer(Modifier.width(HahoTheme.spacing.xs))
                    Text(stringResource(R.string.action_start))
                }
            }
            routine.duaIds.take(ROUTINE_PREVIEW_ROWS).forEachIndexed { i, id ->
                val dua = previews[id] ?: return@forEachIndexed
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.cardPadding, vertical = HahoTheme.spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${i + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                    Column(Modifier.weight(1f)) {
                        ArabicText(
                            dua.arabic,
                            style = AdwamTheme.arabic.arabicSmall,
                            maxLines = 1,
                            clampToWords = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (dua.transliteration.isNotBlank()) {
                            WordClampedText(
                                AnnotatedString(dua.transliteration),
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            val more = routine.duaIds.size - ROUTINE_PREVIEW_ROWS
            if (more > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    pluralStringResource(R.plurals.routine_more, more, more),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = HahoTheme.dimens.cardPadding, vertical = HahoTheme.spacing.sm),
                )
            }
        }
    }
}
