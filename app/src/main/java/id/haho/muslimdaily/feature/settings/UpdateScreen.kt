package id.haho.muslimdaily.feature.settings

import id.haho.muslimdaily.core.ui.startActivitySafely
import id.haho.design.glass.dockBottom
import id.haho.design.glass.headerTop
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassActionButton
import id.haho.design.glass.GlassActionState
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.alpha
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import id.haho.muslimdaily.update.version
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.haho.muslimdaily.BuildConfig
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.AdwamExpressiveScreen
import id.haho.design.component.InfoNote
import id.haho.design.component.SwitchRow
import id.haho.design.glass.GlassAlertDialog
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.update.UpdateStatus
import id.haho.muslimdaily.update.UpdateUiState
import id.haho.muslimdaily.update.UpdateViewModel

data class UpdateActions(
    val onCheck: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onInstall: () -> Unit = {},
    val onAutoCheck: (Boolean) -> Unit = {},
    val onBetaChannel: (Boolean) -> Unit = {},
    val onNotifyUpdates: (Boolean) -> Unit = {},
    val onFixNotifications: () -> Unit = {},
)

/** The activity-scoped updater, shared by the start-up prompt and this screen. */
@Composable
fun activityUpdateViewModel(): UpdateViewModel =
    hiltViewModel(viewModelStoreOwner = LocalActivity.current as ViewModelStoreOwner)

@Composable
fun UpdatesRoute(onBack: () -> Unit) {
    val viewModel = activityUpdateViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val openNotificationSettings = {
        context.startActivitySafely(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.refresh()
        // Refused for good: Android answers without asking, so only the settings page helps.
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false
        ) {
            openNotificationSettings()
        }
    }
    // As on the Reminders screen: ask for the permission, or open the system settings.
    val fixNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    state.status.version?.let { version -> LaunchedEffect(version) { viewModel.markSeen(version) } }
    AdwamExpressiveScreen(title = stringResource(R.string.update_title), onBack = onBack) {
        UpdatesContent(
            state,
            UpdateActions(
                onCheck = viewModel::checkNow,
                onDownload = viewModel::download,
                onInstall = { viewModel.installIntent()?.let(context::startActivitySafely) },
                onAutoCheck = viewModel::setAutoCheck,
                onBetaChannel = viewModel::setBetaChannel,
                onNotifyUpdates = { on ->
                    viewModel.setNotifyUpdates(on)
                    if (on && state.notificationsBlocked) fixNotifications()
                },
                onFixNotifications = fixNotifications,
            ),
        )
    }
}

/** [versionName] is a parameter so screenshots stay the same when the version changes. */
@Composable
fun UpdatesContent(state: UpdateUiState, actions: UpdateActions, versionName: String = BuildConfig.VERSION_NAME) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = headerTop(), bottom = dockBottom() + HahoTheme.spacing.xxl),
    ) {
        SettingsSection(null, Modifier.padding(top = HahoTheme.spacing.md)) {
            row {
                Column(
                    Modifier.padding(HahoTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
                ) {
                    Text(
                        stringResource(R.string.methodology_app_version, versionName),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        lastCheckedLabel(state.lastCheckMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    UpdateStatusBlock(state.status, actions)
                }
            }
        }
        SettingsSection(null, Modifier.padding(top = HahoTheme.spacing.md)) {
            row {
                SwitchRow(
                    title = stringResource(R.string.update_auto),
                    summary = stringResource(R.string.update_auto_summary),
                    checked = state.autoCheck,
                    onCheckedChange = actions.onAutoCheck,
                )
            }
            val blocked = state.autoCheck && state.notifyUpdates && state.notificationsBlocked
            row {
                SwitchRow(
                    title = stringResource(R.string.update_notify),
                    summary = stringResource(if (blocked) R.string.update_notify_blocked else R.string.update_notify_summary),
                    checked = state.notifyUpdates,
                    onCheckedChange = actions.onNotifyUpdates,
                    enabled = state.autoCheck,
                    modifier = if (state.autoCheck) Modifier else Modifier.alpha(DISABLED_ALPHA),
                )
            }
            if (blocked) {
                row {
                    PermissionCard(
                        stringResource(R.string.update_notify_permission),
                        stringResource(R.string.reminders_allow),
                        actions.onFixNotifications,
                        inGroup = true,
                    )
                }
            }
            row {
                SwitchRow(
                    title = stringResource(R.string.update_beta),
                    summary = stringResource(R.string.update_beta_summary),
                    checked = state.betaChannel,
                    onCheckedChange = actions.onBetaChannel,
                )
            }
        }
        InfoNote(
            stringResource(R.string.update_privacy),
            Modifier.padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.md),
            icon = R.drawable.ic_lock,
        )
    }
}

private const val DISABLED_ALPHA = 0.38f

@Composable
private fun lastCheckedLabel(millis: Long): String =
    if (millis <= 0L) {
        stringResource(R.string.update_never_checked)
    } else {
        stringResource(
            R.string.update_last_checked,
            DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(),
        )
    }

/** Status text and the one action that fits it; changes cross-fade. */
@Composable
private fun UpdateStatusBlock(status: UpdateStatus, actions: UpdateActions) {
    val motion = HahoTheme.motion
    AnimatedContent(
        targetState = status,
        contentKey = { if (it is UpdateStatus.Idle || it is UpdateStatus.Checking || it is UpdateStatus.UpToDate) "check" else it::class },
        transitionSpec = { fadeIn(motion.fade()) togetherWith fadeOut(motion.fade()) },
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        label = "updateStatus",
    ) { s ->
        Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            when (s) {
                UpdateStatus.Idle, UpdateStatus.Checking, UpdateStatus.UpToDate -> {
                    if (s == UpdateStatus.UpToDate) {
                        Text(stringResource(R.string.update_up_to_date), style = MaterialTheme.typography.bodyLarge)
                    }
                    GlassActionButton(
                        label = stringResource(R.string.update_check),
                        onClick = actions.onCheck,
                        state = if (s == UpdateStatus.Checking) GlassActionState.Pending else GlassActionState.Idle,
                        pendingLabel = stringResource(R.string.update_checking),
                        kind = if (s == UpdateStatus.UpToDate) GlassButtonKind.Outlined else GlassButtonKind.Filled,
                    )
                    if (s == UpdateStatus.Checking) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                is UpdateStatus.Available -> {
                    Text(stringResource(R.string.update_available, s.update.version), style = MaterialTheme.typography.bodyLarge)
                    ReleaseNotes(s.update.notes)
                    GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Filled) { item(actions.onDownload) { Text(stringResource(R.string.update_download)) } }
                }
                is UpdateStatus.Downloading -> DownloadProgress(s.progress)
                is UpdateStatus.Ready -> {
                    Text(stringResource(R.string.update_ready, s.update.version), style = MaterialTheme.typography.bodyLarge)
                    GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Filled) { item(actions.onInstall) { Text(stringResource(R.string.update_install)) } }
                }
                is UpdateStatus.Failed -> {
                    Text(stringResource(R.string.update_failed), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                    GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Outlined) {
                        item(if (s.update != null) actions.onDownload else actions.onCheck) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgress(progress: Float) {
    Text(
        if (progress >= 0f) {
            stringResource(R.string.update_downloading_percent, (progress * 100).toInt())
        } else {
            stringResource(R.string.update_downloading)
        },
        style = MaterialTheme.typography.bodyLarge,
    )
    if (progress >= 0f) {
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    } else {
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun ReleaseNotes(notes: String) {
    if (notes.isBlank()) return
    Text(
        notes,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
    )
}

/** Shown on start when the daily check finds a newer build. */
@Composable
fun UpdatePromptDialog(state: UpdateUiState, actions: UpdateActions, onDismiss: () -> Unit) {
    val status = state.status
    val update = when (status) {
        is UpdateStatus.Available -> status.update
        is UpdateStatus.Downloading -> status.update
        is UpdateStatus.Ready -> status.update
        is UpdateStatus.Failed -> status.update
        else -> null
    } ?: return
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_available, update.version)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
                when (status) {
                    is UpdateStatus.Downloading -> DownloadProgress(status.progress)
                    is UpdateStatus.Failed -> Text(stringResource(R.string.update_failed), color = MaterialTheme.colorScheme.error)
                    else -> ReleaseNotes(update.notes.ifBlank { stringResource(R.string.update_prompt_body) })
                }
            }
        },
        confirmButton = {
            when (status) {
                is UpdateStatus.Ready -> GlassButton(onClick = actions.onInstall) { Text(stringResource(R.string.update_install)) }
                is UpdateStatus.Downloading -> {}
                is UpdateStatus.Failed -> GlassButton(onClick = actions.onDownload) { Text(stringResource(R.string.action_retry)) }
                else -> GlassButton(onClick = actions.onDownload) { Text(stringResource(R.string.update_download)) }
            }
        },
        dismissButton = { GlassOutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.update_later)) } },
    )
}
