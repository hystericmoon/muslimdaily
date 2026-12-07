package id.haho.muslimdaily.feature.settings

import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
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
fun MethodologyContent(contentVersion: Int?, versionName: String = BuildConfig.VERSION_NAME) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl)) {
        Section(R.string.methodology_scope_title, R.string.methodology_scope_body)
        Section(R.string.methodology_sources_title, R.string.methodology_sources_body)
        Section(R.string.methodology_grading_title, R.string.methodology_grading_body)
        Section(R.string.methodology_counts_title, R.string.methodology_counts_body)
        Section(R.string.methodology_audio_title, R.string.methodology_audio_body)
        Section(R.string.methodology_review_title, R.string.methodology_reviewer)
        Section(R.string.methodology_prayer_title, R.string.methodology_prayer_body)
        SettingsSection(stringResource(R.string.methodology_version_title)) {
            row { InfoRow(stringResource(R.string.methodology_content_version, contentVersion?.toString() ?: "–")) }
            row { InfoRow(stringResource(R.string.methodology_app_version, versionName)) }
        }
    }
}

@Composable
private fun Section(title: Int, body: Int) {
    SettingsSection(stringResource(title)) {
        row {
            Text(
                stringResource(body),
                style = HahoTheme.reading.bodyLarge,
                modifier = Modifier.fillMaxWidth().padding(HahoTheme.spacing.lg),
            )
        }
    }
}
