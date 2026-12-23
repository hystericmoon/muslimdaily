package id.haho.muslimdaily.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import id.haho.design.component.ListGroup
import id.haho.design.glass.glassCardContainer
import id.haho.design.glass.glassCardSurface
import id.haho.design.component.ListGroupScope
import id.haho.design.component.SectionHeader
import id.haho.design.theme.HahoTheme

/** One row (glass, opaque on the SOLID tier) of a [ListGroup] that holds an existing settings row (stepper, switch, segmented, text). */
@Composable
internal fun GroupRow(shape: Shape, content: @Composable () -> Unit) {
    val container = MaterialTheme.colorScheme.surfaceContainer
    Surface(shape = shape, color = glassCardContainer(container), modifier = Modifier.fillMaxWidth().glassCardSurface(shape, container)) { content() }
}

/** Adds a [GroupRow] to a [ListGroup]. */
internal fun ListGroupScope.row(content: @Composable () -> Unit) = custom { shape -> GroupRow(shape, content) }

/**
 * A titled Expressive group: a [SectionHeader] (skipped when [title] is null) and a [ListGroup] of
 * opaque rows with the gutter around it. Replaces the old `SettingsGroup` card.
 */
@Composable
internal fun SettingsSection(
    title: String?,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    /** False when a row shows Arabic, see [ListGroup]. */
    rise: Boolean = true,
    content: ListGroupScope.() -> Unit,
) {
    Column(modifier) {
        if (title != null) SectionHeader(title, titleModifier = titleModifier)
        ListGroup(Modifier.padding(horizontal = HahoTheme.dimens.screenGutter), rise, content)
    }
}
