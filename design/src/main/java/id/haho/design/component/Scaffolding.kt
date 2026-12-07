package id.haho.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import id.haho.design.glass.LocalDockInset
import id.haho.design.glass.liftAboveDock
import id.haho.design.glass.GlassToastHost
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.rememberGlassToastState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import id.haho.design.glass.Glass
import id.haho.design.glass.enterReveal
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import id.haho.design.R
import id.haho.design.theme.HahoTheme

/** A friendly, centred empty / not-yet-available state with an optional action. */
@Composable
fun EmptyState(
    @DrawableRes icon: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    /** For the title, e.g. to move focus to it when the screen appears. */
    titleModifier: Modifier = Modifier,
    action: @Composable ColumnScope.() -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(HahoTheme.spacing.xl).enterReveal(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        // A tonal circle behind the icon (opaque, decorative): `primary` is kept for things you tap.
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(HahoTheme.dimens.icon + 8.dp),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = titleModifier.semantics { heading() },
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

/**
 * Section title inside a list. Marked as a heading for TalkBack navigation. [trailing] sits at the end
 * of the line; from 150 % text it drops under the title so neither is squeezed.
 */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    /** Applied to the title text itself, e.g. a focus requester. */
    titleModifier: Modifier = Modifier,
) {
    val padding = PaddingValues(
        start = HahoTheme.dimens.screenGutter,
        end = HahoTheme.spacing.sm,
        top = HahoTheme.spacing.xl,
        bottom = HahoTheme.spacing.sm,
    )
    val title: @Composable (Modifier) -> Unit = {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = it.then(titleModifier).semantics { heading() },
        )
    }
    if (trailing != null && LocalDensity.current.fontScale >= 1.5f) {
        Column(modifier.fillMaxWidth().padding(padding)) {
            title(Modifier)
            Row(verticalAlignment = Alignment.CenterVertically) { trailing() }
        }
    } else {
        Row(modifier.fillMaxWidth().padding(padding), verticalAlignment = Alignment.CenterVertically) {
            title(Modifier.weight(1f))
            trailing?.invoke(this)
        }
    }
}

@HahoPreviews
@Composable
private fun EmptyStatePreview() = HahoPreviewSurface {
    EmptyState(
        icon = R.drawable.haho_ic_info,
        title = "Nothing here yet",
        body = "Items you add will appear here.",
    )
}
