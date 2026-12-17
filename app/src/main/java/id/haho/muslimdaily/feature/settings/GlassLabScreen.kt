package id.haho.muslimdaily.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassCard
import id.haho.design.glass.GlassSlider
import id.haho.design.glass.GlassSwitch
import id.haho.design.glass.GlassTonalButton
import id.haho.design.glass.GlassTuning
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen

/** Hidden screen for sideload builds: tunes [GlassTuning] live. Nothing is saved. */
@Composable
fun GlassLabRoute(onBack: () -> Unit) {
    AdwamExpressiveScreen(title = stringResource(R.string.glass_lab_title), onBack = onBack) { GlassLabContent() }
}

@Composable
private fun LabSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("%.2f".format(value), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        GlassSlider(value = value, onValueChange = onChange, name = label, valueDescription = "%.2f".format(value), modifier = Modifier.fillMaxWidth(), valueRange = range)
    }
}

@Composable
fun GlassLabContent() {
    val g = GlassTuning
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl, start = HahoTheme.spacing.lg, end = HahoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
    ) {
        LabSlider(stringResource(R.string.glass_lab_saturation), g.saturation, 1f..2.5f) { g.saturation = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.glass_lab_dispersion), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            GlassSwitch(checked = g.dispersion, onCheckedChange = { g.dispersion = it })
        }
        LabSlider(stringResource(R.string.glass_lab_edge_width), g.edgeWidth, 0f..4f) { g.edgeWidth = it }
        LabSlider(stringResource(R.string.glass_lab_edge_alpha), g.edgeAlpha, 0f..1f) { g.edgeAlpha = it }
        LabSlider(stringResource(R.string.glass_lab_lens_height), g.lensHeight, 0f..32f) { g.lensHeight = it }
        LabSlider(stringResource(R.string.glass_lab_lens_amount), g.lensAmount, 0f..48f) { g.lensAmount = it }
        LabSlider(stringResource(R.string.glass_lab_blur), g.blur, 0f..40f) { g.blur = it }
        LabSlider(stringResource(R.string.glass_lab_shine), g.shine, 0f..1f) { g.shine = it }
        LabSlider(stringResource(R.string.glass_lab_tint), g.tint, 0.4f..1f) { g.tint = it }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.glass_lab_card_glass), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            GlassSwitch(checked = g.cardGlass, onCheckedChange = { g.cardGlass = it })
        }
        GlassTonalButton(onClick = { g.reset() }) { Text(stringResource(R.string.glass_lab_reset)) }

        Box(Modifier.fillMaxWidth().padding(top = HahoTheme.spacing.md)) {
            Row(Modifier.fillMaxWidth().height(120.dp)) {
                listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA)).forEach {
                    Box(Modifier.weight(1f).fillMaxSize().background(it))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(HahoTheme.spacing.md),
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassButton(onClick = {}) { Text(stringResource(R.string.glass_lab_title)) }
                GlassTonalButton(onClick = {}) { Text(stringResource(R.string.glass_lab_reset)) }
                GlassCard(Modifier.size(width = 72.dp, height = 56.dp)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.glass_lab_blur), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
