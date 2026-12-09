package id.haho.muslimdaily.feature.duas.components

import id.haho.design.glass.glassIconWell
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import id.haho.design.glass.cardGlassActive
import id.haho.design.glass.glassCardSurface
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.model.Dua

/** The 20dp corner of the Wasl list card and the category tiles (`.list`, `.cat`). */
val WaslTileShape = RoundedCornerShape(20.dp)

/**
 * A card with a hairline, as in the Wasl design (the lists and the Arabic block). Glass over the page
 * background (rim instead of the hairline) unless [glass] is false or the tier is SOLID. Pass false
 * where content inside needs an opaque fill (the timetable's sticky date column).
 */
@Composable
fun WaslCard(
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape: androidx.compose.ui.graphics.Shape = MaterialTheme.shapes.large,
    glass: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glassOn = glass && cardGlassActive()
    Surface(
        shape = shape,
        color = if (glassOn) androidx.compose.ui.graphics.Color.Transparent else color,
        border = if (glassOn) null else BorderStroke(HahoTheme.dimens.divider, MaterialTheme.colorScheme.outlineVariant),
        modifier = if (glassOn) modifier.glassCardSurface(shape, color) else modifier,
    ) { Column(content = content) }
}

/** A 40dp rounded square holding an accent icon, the leading mark of a list row. Decorative. */
@Composable
fun IconTile(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(40.dp)
            // Light mode: white, like the glass around it (owner, 9 Dec 2026).
            .background(glassIconWell(MaterialTheme.colorScheme, MaterialTheme.colorScheme.surfaceContainerHigh), MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
    }
}

/**
 * Source and grading as a full-width row: the grading in bold, the references under it. Opens the
 * reference sheet. Nothing is shown for a dua with neither.
 */
@Composable
fun SourceRow(dua: Dua, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val title = sourceChipLabel(dua)
    if (title.isBlank()) return
    val references = dua.sources.joinToString("; ") { sourceLabel(it) }
    val description = stringResource(R.string.dua_source_chip_description, if (dua.grading != null && references.isNotBlank()) "$title, $references" else title)
    Surface(
        onClick = { open = true },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description; role = Role.Button },
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = HahoTheme.spacing.md, vertical = HahoTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Icon(
                painterResource(if (dua.grading != null) R.drawable.ic_verified else R.drawable.ic_menu_book),
                null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (dua.grading != null && references.isNotBlank()) {
                    Text(references, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (open) SourceSheet(dua) { open = false }
}
