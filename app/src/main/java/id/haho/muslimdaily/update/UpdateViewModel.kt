package id.haho.muslimdaily.update

import id.haho.muslimdaily.core.logCatching
import id.haho.muslimdaily.notifications.Notifier
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data class Available(val update: AvailableUpdate) : UpdateStatus
    /** [progress] is 0..1, or negative when the size is unknown. */
    data class Downloading(val update: AvailableUpdate, val progress: Float) : UpdateStatus
    data class Ready(val update: AvailableUpdate, val apk: File) : UpdateStatus
    data class Failed(val update: AvailableUpdate?) : UpdateStatus
}

/** The newer version this status is about, if any. */
val UpdateStatus.version: String?
    get() = when (this) {
        is UpdateStatus.Available -> update.version
        is UpdateStatus.Downloading -> update.version
        is UpdateStatus.Ready -> update.version
        is UpdateStatus.Failed -> update?.version
        else -> null
    }

data class UpdateUiState(
    val enabled: Boolean = false,
    val autoCheck: Boolean = true,
    val notifyUpdates: Boolean = true,
    /** Notifications are off for the app or for the update channel. */
    val notificationsBlocked: Boolean = false,
    val betaChannel: Boolean = false,
    val lastCheckMillis: Long = 0L,
    val status: UpdateStatus = UpdateStatus.Idle,
    /** Show the "update available" dialog (from the automatic daily check). */
    val prompt: Boolean = false,
)

/** Shared between the start-up prompt and the Settings → Pembaruan aplikasi screen (activity scope). */
@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val repository: UpdateRepository,
    private val checks: UpdateCheckScheduler,
    private val notifier: Notifier,
) : ViewModel() {

    private val _state = MutableStateFlow(
        UpdateUiState(
            enabled = repository.enabled,
            autoCheck = repository.autoCheck,
            notifyUpdates = repository.notifyUpdates,
            notificationsBlocked = !notifier.canPostUpdate(),
            betaChannel = repository.betaChannel,
            lastCheckMillis = repository.lastShownCheckMillis,
        ),
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var job: Job? = null

    /** Silent daily check on start; only surfaces a dialog when an update exists. */
    fun autoCheck(nowMillis: Long = System.currentTimeMillis()) {
        if (!repository.isAutoCheckDue(nowMillis) || job?.isActive == true) return
        job = viewModelScope.launch {
            val found = logCatching("UpdateViewModel") { repository.check(nowMillis) }.getOrNull()
            _state.update {
                it.copy(
                    lastCheckMillis = repository.lastShownCheckMillis,
                    status = found?.let(UpdateStatus::Available) ?: it.status,
                    prompt = found != null,
                )
            }
        }
    }

    fun checkNow() {
        if (!repository.enabled || job?.isActive == true) return
        _state.update { it.copy(status = UpdateStatus.Checking) }
        job = viewModelScope.launch {
            val result = runCatching { repository.check() }
            _state.update {
                it.copy(
                    lastCheckMillis = repository.lastShownCheckMillis,
                    status = result.fold(
                        onSuccess = { found -> found?.let(UpdateStatus::Available) ?: UpdateStatus.UpToDate },
                        onFailure = { UpdateStatus.Failed(null) },
                    ),
                )
            }
        }
    }

    /**
     * The update notification was tapped: the App updates screen checks and shows the result, so
     * the start-up dialog stays away.
     */
    fun openFromNotification() {
        dismissPrompt()
        val status = _state.value.status
        if (status is UpdateStatus.Checking || status is UpdateStatus.Downloading || status is UpdateStatus.Ready) return
        // Only the silent start-up check can still be running here; its dialog is not wanted now.
        job?.cancel()
        job = null
        checkNow()
    }

    /** Re-reads what can change while the app is in the background. */
    fun refresh() = _state.update {
        it.copy(lastCheckMillis = repository.lastShownCheckMillis, notificationsBlocked = !notifier.canPostUpdate())
    }

    /** The update was on screen. */
    fun markSeen(version: String) = checks.markSeen(version)

    fun download() {
        val update = when (val s = _state.value.status) {
            is UpdateStatus.Available -> s.update
            is UpdateStatus.Failed -> s.update ?: return
            else -> return
        }
        if (job?.isActive == true) return
        _state.update { it.copy(status = UpdateStatus.Downloading(update, 0f)) }
        job = viewModelScope.launch {
            val result = runCatching {
                repository.download(update) { p ->
                    _state.update { s -> s.copy(status = UpdateStatus.Downloading(update, p)) }
                }
            }
            _state.update {
                it.copy(
                    status = result.fold(
                        onSuccess = { apk -> UpdateStatus.Ready(update, apk) },
                        onFailure = { UpdateStatus.Failed(update) },
                    ),
                )
            }
        }
    }

    /** The intent to start: the system installer, or first the "install unknown apps" setting. */
    fun installIntent(): Intent? {
        val ready = _state.value.status as? UpdateStatus.Ready ?: return null
        return if (repository.canInstall()) repository.installIntent(ready.apk) else repository.installPermissionIntent()
    }

    fun dismissPrompt() = _state.update { it.copy(prompt = false) }

    /** Switching channel checks again at once, so a tester sees the beta straight away. */
    fun setBetaChannel(enabled: Boolean) {
        repository.betaChannel = enabled
        _state.update { it.copy(betaChannel = enabled) }
        checkNow()
    }

    fun setAutoCheck(enabled: Boolean) {
        repository.autoCheck = enabled
        _state.update { it.copy(autoCheck = enabled) }
        checks.sync()
    }

    fun setNotifyUpdates(enabled: Boolean) {
        repository.notifyUpdates = enabled
        _state.update { it.copy(notifyUpdates = enabled) }
        checks.sync()
    }
}
