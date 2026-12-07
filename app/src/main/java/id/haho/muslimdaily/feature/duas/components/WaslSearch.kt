package id.haho.muslimdaily.feature.duas.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import id.haho.design.motion.morphShapeOf
import id.haho.design.motion.rememberMorph
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R

/** The Wasl search pill as a button: it only looks like a field and opens the search page. */
@Composable
fun WaslSearchButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(HahoTheme.dimens.divider, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().semantics { role = Role.Button },
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Icon(painterResource(R.drawable.ic_search), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The Wasl search pill as an editable field: 56dp, surfaceContainerHigh, with a clear button once
 * there is text. [label] is the hint and the spoken name; [clearLabel] names the clear button.
 */
@Composable
fun WaslSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    label: String,
    clearLabel: String,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    // Focus morphs the pill into the expanded search state: the corners tighten, the field lifts a
    // touch (scale 1.02) and its fill and outline step up. Transform and colour only; reduced motion snaps.
    var focused by remember { mutableStateOf(false) }
    val morph = rememberMorph(focused)
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = morphShapeOf(morph.progress, 28.dp, 20.dp),
        color = lerp(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest, morph.progress.coerceIn(0f, 1f)),
        border = BorderStroke(
            HahoTheme.dimens.divider,
            lerp(scheme.outlineVariant, scheme.outline, morph.progress.coerceIn(0f, 1f)),
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.hasFocus }
            .graphicsLayer {
                val sc = 1f + 0.02f * morph.progress
                scaleX = sc
                scaleY = sc
            },
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(start = HahoTheme.spacing.lg, end = HahoTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Icon(painterResource(R.drawable.ic_search), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.weight(1f).then(fieldModifier).semantics { contentDescription = label },
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 56.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), clearLabel)
                }
            }
        }
    }
}
