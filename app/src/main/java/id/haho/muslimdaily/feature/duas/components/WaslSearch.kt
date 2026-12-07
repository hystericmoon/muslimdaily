package id.haho.muslimdaily.feature.duas.components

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.font.FontWeight
import id.haho.design.glass.glassSurface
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

/** The Wasl search pill as a button (GlassSearch's 48 dp round glass field): it only looks like a field and opens the search page. */
@Composable
fun WaslSearchButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = modifier.fillMaxWidth().glassSurface(CircleShape).semantics { role = Role.Button },
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(horizontal = HahoTheme.spacing.lg, vertical = HahoTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
        ) {
            Icon(painterResource(R.drawable.ic_search), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The Wasl search pill as an editable field, in Liquid Glass UI's GlassSearch geometry: 48 dp tall
 * (HEIGHT), fully round, one body of glass with a press that lights it (no focus scale or corner
 * change: the library has none). The clear button is the library's droplet cross: it comes in over
 * 300 ms after 150 ms (scale .4 to 1, opacity 0 to .7, `cubic-bezier(.2,.8,.2,1)`) and leaves in
 * 150 ms; with reduced motion it only fades. [label] is the hint and the spoken name; [clearLabel]
 * names the clear button.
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
    val motion = HahoTheme.motion
    val hasText = query.isNotEmpty()
    // Library `ease`: cubic-bezier(.2,.8,.2,1). In: 300 ms after 150 ms. Out: 150 ms.
    val ease = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    val clear by animateFloatAsState(
        if (hasText) 1f else 0f,
        if (motion.reduced) tween(150) else if (hasText) tween(300, delayMillis = 150, easing = ease) else tween(150, easing = ease),
        label = "searchClear",
    )
    Row(
        modifier
            .fillMaxWidth()
            .glassSurface(CircleShape)
            .heightIn(min = 48.dp)
            .padding(start = HahoTheme.spacing.lg, end = HahoTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
    ) {
        Icon(painterResource(R.drawable.ic_search), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier.weight(1f).then(fieldModifier).semantics { contentDescription = label },
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    inner()
                }
            },
        )
        if (hasText || clear > 0.01f) {
            IconButton(
                onClick = { onQueryChange("") },
                enabled = hasText,
                modifier = Modifier.graphicsLayer {
                    val sc = if (motion.reduced) 1f else 0.4f + 0.6f * clear
                    scaleX = sc
                    scaleY = sc
                    alpha = 0.7f * clear
                },
            ) {
                Icon(painterResource(R.drawable.ic_close), clearLabel)
            }
        }
    }
}
