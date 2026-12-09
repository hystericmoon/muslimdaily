package id.haho.muslimdaily.feature.settings

import id.haho.design.glass.GlassAccordion
import id.haho.design.glass.GlassAccordionItem
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.BuildConfig
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.InfoRow
import id.haho.design.theme.HahoTheme

@Composable
fun MethodologyRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val version by viewModel.contentVersion.collectAsStateWithLifecycle()
    AdwamExpressiveScreen(title = stringResource(R.string.settings_methodology), onBack = onBack) {
        MethodologyContent(version)
    }
}

@Composable
fun MethodologyContent(
    contentVersion: Int?,
    versionName: String = BuildConfig.VERSION_NAME,
    initiallyOpen: Set<Int> = emptySet(),
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        val items = listOf(
            R.string.methodology_scope_title to R.string.methodology_scope_body,
            R.string.methodology_sources_title to R.string.methodology_sources_body,
            R.string.methodology_grading_title to R.string.methodology_grading_body,
            R.string.methodology_counts_title to R.string.methodology_counts_body,
            R.string.methodology_audio_title to R.string.methodology_audio_body,
            R.string.methodology_review_title to R.string.methodology_reviewer,
            R.string.methodology_prayer_title to R.string.methodology_prayer_body,
        ).map { (title, body) -> GlassAccordionItem(stringResource(title), stringResource(body)) }
        GlassAccordion(
            items,
            Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
            initiallyOpen = initiallyOpen,
        )
        SettingsSection(stringResource(R.string.methodology_version_title)) {
            row { InfoRow(stringResource(R.string.methodology_content_version, contentVersion?.toString() ?: "–")) }
            row { InfoRow(stringResource(R.string.methodology_app_version, versionName)) }
        }
    }
}
