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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import id.haho.design.glass.glassFieldSurface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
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
        modifier = modifier.fillMaxWidth().glassFieldSurface(CircleShape).semantics { role = Role.Button },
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
 * The Wasl search pill as an editable field, in Liquid Glass UI's GlassSearch: 48 dp tall, fully
 * round glass (tint 0.74, blur 3.5 dp). The clear button is the library's droplet: while text
 * exists it pinches off the end of the field as its own round glass drop (room = 48 dp + 8 dp gap)
 * on the engine's droplet springs (out: stiffness 25, ratio 0.72; melting back in: stiffness 169,
 * ratio 0.7), and its cross arrives from 0.7 to 0.99 of the way out (scale from 0.4, opacity 0 to
 * 1). Not 1:1: no metaball neck between field and drop, no results layers or marquee. Reduced
 * motion: the drop lands at once. [label] is the hint and the spoken name; [clearLabel] names the
 * drop.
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
    val out = remember { Animatable(if (hasText) 1f else 0f) }
    LaunchedEffect(hasText, motion.reduced) {
        val spec: AnimationSpec<Float> = when {
            motion.reduced -> snap()
            hasText -> spring(0.72f, 25f)
            else -> spring(0.7f, 169f)
        }
        out.animateTo(if (hasText) 1f else 0f, spec)
    }
    val room = 56.dp // droplet 48 dp + 8 dp gap (library: fit = (width - 120) / (48 + 8))
    Box(modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .layout { m, c ->
                    val cut = (room.roundToPx() * out.value.coerceIn(0f, 1f)).toInt()
                    val w = (c.maxWidth - cut).coerceAtLeast(0)
                    val pl = m.measure(c.copy(minWidth = w, maxWidth = w))
                    layout(c.maxWidth, pl.height) { pl.place(0, 0) }
                }
                .glassFieldSurface(CircleShape)
                .heightIn(min = 48.dp)
                .padding(horizontal = HahoTheme.spacing.lg),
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
        }
        if (hasText || out.value > 0.01f) {
            val t = out.value
            // Cross: from 0.7 to 0.99 of the way out, scale from 0.4, opacity 0 to 1.
            val cross = ((t - 0.7f) / 0.29f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .graphicsLayer {
                        // Starts inside the field's end, travels out to the edge, growing from the body.
                        translationX = -(1f - t.coerceIn(0f, 1f)) * room.toPx()
                        val sc = (0.5f + 0.5f * t).coerceIn(0.5f, 1.1f)
                        scaleX = sc
                        scaleY = sc
                        alpha = (t * 4f).coerceIn(0f, 1f)
                    }
                    .size(48.dp)
                    .glassFieldSurface(CircleShape)
                    .clip(CircleShape)
                    .clickable(enabled = hasText, role = Role.Button, onClick = { onQueryChange("") })
                    .semantics { contentDescription = clearLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_close), null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer {
                        val sc = if (motion.reduced) 1f else 0.4f + 0.6f * cross
                        scaleX = sc
                        scaleY = sc
                        alpha = cross
                    },
                )
            }
        }
    }
}
