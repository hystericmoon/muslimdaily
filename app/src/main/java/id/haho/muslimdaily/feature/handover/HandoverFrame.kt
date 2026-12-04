package id.haho.muslimdaily.feature.handover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.feature.duas.components.WaslCard
import id.haho.muslimdaily.feature.duas.components.WaslTileShape

/** The Wasl frame of the two handover screens: one flat card, centred and scrollable so large text never clips. */
@Composable
internal fun HandoverFrame(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.lg)) {
            WaslCard(Modifier.widthIn(max = 560.dp), shape = WaslTileShape) { content() }
        }
    }
}
