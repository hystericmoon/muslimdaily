package id.haho.muslimdaily

import id.haho.muslimdaily.core.ui.startActivitySafely
import id.haho.muslimdaily.core.designsystem.component.LocalMasjidArt
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.flow.onEach
import dagger.hilt.android.qualifiers.ApplicationContext
import id.haho.muslimdaily.core.ui.ThemeCache
import id.haho.muslimdaily.BuildConfig
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.glass.GlassButton
import id.haho.design.glass.GlassBackdrop
import id.haho.design.glass.frostWhenOverlayOpen
import android.content.Context
import android.content.Intent
import id.haho.muslimdaily.core.ui.AppLanguage
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import id.haho.muslimdaily.update.version
import id.haho.design.theme.isDark
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import id.haho.muslimdaily.feature.settings.diagnostics.sendFeedback
import id.haho.muslimdaily.feature.settings.diagnostics.DiagnosticsViewModel
import id.haho.muslimdaily.core.diagnostics.CrashLog
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import id.haho.design.glass.GlassAlertDialog
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.data.review.ReviewRepository
import id.haho.muslimdaily.feature.settings.UpdateActions
import id.haho.muslimdaily.feature.settings.UpdatePromptDialog
import id.haho.muslimdaily.navigation.AppRoot
import id.haho.muslimdaily.update.UpdateViewModel
import id.haho.muslimdaily.navigation.forCurrentNavLayout
import id.haho.muslimdaily.navigation.markNavLayout
import id.haho.muslimdaily.notifications.Destination
import id.haho.muslimdaily.notifications.Notifier
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import id.haho.muslimdaily.feature.onboarding.OnboardingRoute
import id.haho.muslimdaily.feature.handover.MovedScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import id.haho.muslimdaily.feature.handover.LegacyImportScreen
import id.haho.muslimdaily.feature.handover.LegacyImportViewModel
import id.haho.muslimdaily.data.handover.Handover
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import id.haho.muslimdaily.feature.whatsnew.WhatsNew
import id.haho.muslimdaily.feature.whatsnew.WhatsNewDialog
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val updates: UpdateViewModel by viewModels()
    private val diagnostics: DiagnosticsViewModel by viewModels()

    /** Screen requested by a notification tap; consumed by [AppRoot]. */
    private val destination = MutableStateFlow<Destination?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        destination.value = intent.destination()
        if (destination.value == Destination.UPDATES) updates.openFromNotification()
    }

    private fun Intent.destination(): Destination? =
        getStringExtra(Notifier.EXTRA_DESTINATION)?.let { runCatching { Destination.valueOf(it) }.getOrNull() }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.markNavLayout()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeCache.paintWindow(this)
        enableEdgeToEdge()
        // Saved state from a build with another set of tabs (the removed Alat graph) would crash the nav restore.
        val restored = savedInstanceState.forCurrentNavLayout()
        super.onCreate(restored)
        if (restored == null) {
            destination.value = intent.destination()
            // From the update notification the App updates screen shows the result instead of a dialog.
            if (destination.value == Destination.UPDATES) updates.openFromNotification() else updates.autoCheck()
        }
        setContent {
            val pending by destination.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val reviewDue by viewModel.reviewDue.collectAsStateWithLifecycle()
            val onboarding by viewModel.showOnboarding.collectAsStateWithLifecycle()
            // Once the data has gone to the new Adwam app, this app only points there.
            var movedTo by remember { mutableStateOf(Handover.movedTo(this)) }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { movedTo = Handover.movedTo(this@MainActivity) }
            // System bar icons follow the app's theme (light or dark), not the phone's dark mode.
            val darkTheme = settings.themeMode.isDark()
            DisposableEffect(darkTheme) {
                val bar = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
                onDispose {}
            }
            AdwamTheme(
                themeMode = settings.themeMode,
                colorTheme = settings.colorTheme,
                arabicScale = settings.arabicScale,
                translationScale = settings.translationScale,
                glass = settings.glassEffect,
                arabicFont = settings.arabicFont,
            ) {
                CompositionLocalProvider(LocalMasjidArt provides settings.masjidArt) { GlassBackdrop {
                    movedTo?.let { moved ->
                        MovedScreen(moved)
                        return@GlassBackdrop
                    }
                    // First launch as id.haho.adwam with the previous app installed: bring its data over.
                    val legacy: LegacyImportViewModel = hiltViewModel()
                    val legacyStep by legacy.step.collectAsStateWithLifecycle()
                    if (legacyStep != LegacyImportViewModel.Step.HIDDEN) {
                        LegacyImportScreen(legacyStep, legacy.legacyPackage, onMove = legacy::move, onFinish = legacy::finish)
                        return@GlassBackdrop
                    }
                    when (onboarding) {
                        null -> Unit // settings still loading: a blank backdrop for a moment
                        true -> OnboardingRoute()
                        false -> AppRoot(
                            reviewDueCount = reviewDue,
                            pendingDestination = pending,
                            haptics = settings.haptics,
                            onDestinationHandled = { destination.value = null },
                            modifier = Modifier.frostWhenOverlayOpen(),
                        )
                    }
                    val whatsNew by viewModel.whatsNew.collectAsStateWithLifecycle()
                    if (onboarding == false && whatsNew.isNotEmpty()) {
                        WhatsNewDialog(whatsNew, onDismiss = viewModel::dismissWhatsNew)
                    }
                    // Once per new crash report: offer to send it, never send it silently.
                    var crashPending by remember { mutableStateOf(CrashLog.unseen(this@MainActivity) != null) }
                    val crashScope = rememberCoroutineScope()
                    if (crashPending && onboarding == false) {
                        GlassAlertDialog(
                            onDismissRequest = { CrashLog.markSeen(this@MainActivity); crashPending = false },
                            title = { Text(stringResource(R.string.crash_prompt_title)) },
                            text = { Text(stringResource(R.string.crash_prompt_body)) },
                            confirmButton = {
                                GlassButton(onClick = {
                                    CrashLog.markSeen(this@MainActivity)
                                    crashPending = false
                                    crashScope.launch { sendFeedback(this@MainActivity, diagnostics.load()) }
                                }) { Text(stringResource(R.string.crash_prompt_send)) }
                            },
                            dismissButton = {
                                GlassOutlinedButton(onClick = { CrashLog.markSeen(this@MainActivity); crashPending = false }) {
                                    Text(stringResource(R.string.crash_prompt_later))
                                }
                            },
                        )
                    }
                    val update by updates.state.collectAsStateWithLifecycle()
                    if (update.prompt) {
                        update.status.version?.let { version -> LaunchedEffect(version) { updates.markSeen(version) } }
                        UpdatePromptDialog(
                            state = update,
                            actions = UpdateActions(
                                onDownload = updates::download,
                                onInstall = { updates.installIntent()?.let(::startActivitySafely) },
                            ),
                            onDismiss = updates::dismissPrompt,
                        )
                    }
                } }
            }
        }
    }
}

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    reviews: ReviewRepository,
    clock: Clock,
) : ViewModel() {
    // Starts in the last light/dark choice (ThemeCache), not the default, so the first frame matches.
    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .onEach { ThemeCache.write(appContext, it.themeMode) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings(themeMode = ThemeCache.read(appContext)))

    /**
     * The first-launch setup is shown to a new install (no location yet), decided once at launch
     * so that picking a location inside the setup doesn't close it; finishing it does.
     */
    private val firstRun = MutableStateFlow<Boolean?>(null)

    /** Release highlights to show once after an update; empty on a fresh install. */
    private val _whatsNew = MutableStateFlow<List<WhatsNew.Release>>(emptyList())
    val whatsNew: StateFlow<List<WhatsNew.Release>> = _whatsNew

    init {
        viewModelScope.launch {
            val s = settingsRepository.settings.first()
            val fresh = !s.onboardingDone && s.location == null
            firstRun.value = fresh
            if (s.whatsNewSeen != BuildConfig.VERSION_NAME) {
                _whatsNew.value = WhatsNew.since(s.whatsNewSeen, BuildConfig.VERSION_NAME, firstRun = fresh)
                if (fresh) settingsRepository.update { whatsNewSeen = BuildConfig.VERSION_NAME }
            }
        }
    }

    fun dismissWhatsNew() {
        _whatsNew.value = emptyList()
        viewModelScope.launch { settingsRepository.update { whatsNewSeen = BuildConfig.VERSION_NAME } }
    }

    val showOnboarding: StateFlow<Boolean?> = combine(firstRun, settingsRepository.settings) { first, s ->
        first?.let { it && !s.onboardingDone }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Badge on the Memorize tab. Re-evaluated on each launch; no streaks or history. */
    val reviewDue: StateFlow<Int> = reviews.dueCount(LocalDate.now(clock))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
