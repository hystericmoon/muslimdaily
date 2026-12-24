package id.haho.muslimdaily.feature.onboarding

import id.haho.muslimdaily.core.ui.startActivitySafely
import id.haho.muslimdaily.core.designsystem.component.AdwamMasjidArt
import androidx.compose.foundation.layout.height
import android.Manifest
import id.haho.design.theme.SquircleShape
import id.haho.design.component.isLargeFontScale
import id.haho.design.glass.GlassButtonKind
import id.haho.design.glass.GlassButtonGroup
import androidx.compose.material3.ButtonDefaults
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import id.haho.design.glass.glassCardContainer
import id.haho.design.glass.glassCardSurface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.haho.muslimdaily.R
import id.haho.design.component.InfoNote
import id.haho.design.component.SwitchRow
import id.haho.design.glass.GlassButton
import id.haho.design.component.ListGroup
import id.haho.design.component.ListGroupDefaults
import id.haho.muslimdaily.feature.settings.GroupRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Surface
import id.haho.design.glass.GlassOutlinedButton
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.model.FIVE_PRAYERS
import id.haho.muslimdaily.data.location.LocationRepository
import id.haho.muslimdaily.feature.settings.LanguageRow
import id.haho.muslimdaily.feature.settings.TextSizeRows
import id.haho.muslimdaily.feature.settings.location.LocationRoute
import id.haho.muslimdaily.data.settings.AdhanMode
import id.haho.muslimdaily.data.settings.AppSettings
import id.haho.muslimdaily.data.settings.SettingsEditor
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.notifications.Notifier
import id.haho.muslimdaily.notifications.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * First-launch setup: location, prayer reminders and the adhkar reminder, each explained before
 * Android's own permission dialog appears. Every choice is optional and can be changed later in
 * Settings; skipping leaves the app fully usable.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val locations: LocationRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: Notifier,
) : ViewModel() {
    val state: StateFlow<AppSettings?> = settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun notificationsAllowed() = notifier.canPost()
    fun exactAllowed() = scheduler.canScheduleExact()

    fun useGps(onResult: (LocationRepository.FixResult) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { locations.updateFromGps() }.getOrDefault(LocationRepository.FixResult.Unavailable))
        }
    }

    fun setPrayerReminders(on: Boolean) {
        viewModelScope.launch { settings.update { FIVE_PRAYERS.forEach { setAdhan(it, if (on) AdhanMode.SOUND else AdhanMode.OFF) } } }
    }

    fun setAdhkarReminders(on: Boolean) {
        viewModelScope.launch {
            settings.update {
                remMorning = on
                remEvening = on
            }
        }
    }

    fun updateSettings(block: SettingsEditor.() -> Unit) {
        viewModelScope.launch { settings.update(block) }
    }

    fun finish() {
        viewModelScope.launch {
            settings.update { onboardingDone = true }
            scheduler.rescheduleAll()
        }
    }
}

@Composable
fun OnboardingRoute(viewModel: OnboardingViewModel = hiltViewModel()) {
    val settings by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var notifications by remember { mutableStateOf(viewModel.notificationsAllowed()) }
    var exact by remember { mutableStateOf(viewModel.exactAllowed()) }
    var locationMessage by remember { mutableStateOf<Int?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifications = viewModel.notificationsAllowed()
        exact = viewModel.exactAllowed()
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            locationMessage = R.string.onboarding_location_finding
            viewModel.useGps { r ->
                locationMessage = when (r) {
                    is LocationRepository.FixResult.Success -> null
                    LocationRepository.FixResult.NoPermission -> R.string.location_permission_denied
                    LocationRepository.FixResult.Unavailable -> R.string.location_unavailable
                }
            }
        } else {
            locationMessage = R.string.onboarding_location_denied
        }
    }
    // A reminder is switched on only together with the permission it needs; turning it on is
    // the moment the user understands why the dialog appears.
    var pendingReminder by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifications = granted
        pendingReminder?.invoke(granted)
        pendingReminder = null
    }
    fun enable(apply: (Boolean) -> Unit) {
        if (notifications || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            apply(true)
        } else {
            pendingReminder = apply
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Choosing a city by hand, for anyone who'd rather not share their location.
    var pickingCity by rememberSaveable { mutableStateOf(false) }
    if (pickingCity) {
        BackHandler { pickingCity = false }
        LocationRoute(onBack = { pickingCity = false })
        return
    }

    val s = settings ?: return
    OnboardingScreen(
        settings = s,
        notificationsAllowed = notifications,
        exactAllowed = exact,
        locationMessage = locationMessage?.let { stringResource(it) },
        actions = OnboardingActions(
            onUseLocation = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onPickCity = { pickingCity = true },
            onUpdateSettings = viewModel::updateSettings,
            onPrayerReminders = { on -> if (on) enable(viewModel::setPrayerReminders) else viewModel.setPrayerReminders(false) },
            onAdhkarReminders = { on -> if (on) enable(viewModel::setAdhkarReminders) else viewModel.setAdhkarReminders(false) },
            onAllowExact = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivitySafely(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri()))
                }
            },
            onFinish = viewModel::finish,
        ),
    )
}

class OnboardingActions(
    val onUseLocation: () -> Unit = {},
    val onPickCity: () -> Unit = {},
    val onUpdateSettings: (SettingsEditor.() -> Unit) -> Unit = {},
    val onPrayerReminders: (Boolean) -> Unit = {},
    val onAdhkarReminders: (Boolean) -> Unit = {},
    val onAllowExact: () -> Unit = {},
    val onFinish: () -> Unit = {},
)

@Composable
fun OnboardingScreen(
    settings: AppSettings,
    notificationsAllowed: Boolean,
    exactAllowed: Boolean,
    locationMessage: String?,
    actions: OnboardingActions,
    /** Off in screenshots, where there is no activity to switch language on. */
    showLanguage: Boolean = true,
) {
    val prayerOn = FIVE_PRAYERS.all { settings.reminders.adhan[it] != AdhanMode.OFF }
    val adhkarOn = settings.reminders.morningAdhkar && settings.reminders.eveningAdhkar
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.lg),
        ) {
            // At large text sizes the words need the room.
            if (!isLargeFontScale()) AdwamMasjidArt(Modifier.fillMaxWidth().height(200.dp))
            Text(
                stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.onboarding_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (showLanguage) {
                ListGroup { custom { shape -> GroupRow(shape) { LanguageRow() } } }
            }

            Step(R.drawable.ic_my_location, stringResource(R.string.onboarding_location_title), stringResource(R.string.onboarding_location_body)) {
                val location = settings.location
                if (location != null) {
                    InfoNote(stringResource(R.string.onboarding_location_set, location.name), icon = R.drawable.ic_location_on)
                } else {
                    // Filled: the main choice. Tonal measured 1.11:1 on its card and read as disabled next to the outlined fallback.
                    GlassButtonGroup(vertical = true, fill = true, kind = GlassButtonKind.Filled) {
                        item(actions.onUseLocation) { Text(stringResource(R.string.onboarding_location_use)) }
                        separator()
                        item(actions.onPickCity) { Text(stringResource(R.string.today_pick_city)) }
                    }
                    InfoNote(locationMessage ?: stringResource(R.string.onboarding_location_later))
                }
            }

            // Text size and reminders are optional and both live in Settings, so they sit folded
            // away: location is the one choice the page asks for.
            MoreCard {
                // Readers who need larger Arabic set it before their first dua, not after finding Settings.
                StepBody(R.drawable.ic_text_fields, stringResource(R.string.display_text_size), stringResource(R.string.onboarding_text_size_body)) {
                    TextSizeRows(settings, actions.onUpdateSettings)
                }

                StepBody(R.drawable.ic_notifications, stringResource(R.string.onboarding_reminders_title), stringResource(R.string.onboarding_reminders_body)) {
                    SwitchRow(
                        title = stringResource(R.string.onboarding_reminders_prayer),
                        checked = prayerOn,
                        onCheckedChange = actions.onPrayerReminders,
                    )
                    SwitchRow(
                        title = stringResource(R.string.onboarding_reminders_adhkar),
                        checked = adhkarOn,
                        onCheckedChange = actions.onAdhkarReminders,
                    )
                    if ((prayerOn || adhkarOn) && !notificationsAllowed) {
                        InfoNote(stringResource(R.string.onboarding_notifications_denied))
                    }
                    if (prayerOn && !exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        InfoNote(stringResource(R.string.onboarding_exact_body))
                        GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = actions.onAllowExact) { Text(stringResource(R.string.onboarding_exact_allow)) }
                    }
                }
            }
            InfoNote(stringResource(R.string.onboarding_later))
        }
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.md),
        ) {
            GlassButtonGroup(vertical = isLargeFontScale(), fill = true, kind = GlassButtonKind.Filled) { item(actions.onFinish) { Text(stringResource(R.string.onboarding_start)) } }
        }
    }
}

/** An opaque grouped card: `surfaceContainer`, 16 dp corners, no border. */
@Composable
private fun OnboardingCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = SquircleShape(ListGroupDefaults.OuterCorner)
    val container = MaterialTheme.colorScheme.surfaceContainer
    Surface(
        shape = shape,
        color = glassCardContainer(container),
        modifier = Modifier.fillMaxWidth().glassCardSurface(shape, container),
    ) { Column(content = content) }
}

@Composable
private fun MoreCard(content: @Composable () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    OnboardingCard {
        Column(verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = HahoTheme.dimens.minTouchTarget)
                    .clickable(role = Role.Button, onClickLabel = stringResource(if (expanded) R.string.onboarding_more_collapse else R.string.onboarding_more_expand)) {
                        expanded = !expanded
                    }
                    .padding(HahoTheme.spacing.lg)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
            ) {
                Icon(painterResource(R.drawable.ic_settings), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(HahoTheme.dimens.icon))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.onboarding_more_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(
                        stringResource(R.string.onboarding_more_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    painterResource(if (expanded) R.drawable.ic_keyboard_arrow_up else R.drawable.ic_keyboard_arrow_down),
                    null,
                    modifier = Modifier.size(HahoTheme.dimens.icon),
                )
            }
            if (expanded) {
                Column(
                    Modifier.padding(start = HahoTheme.spacing.md, end = HahoTheme.spacing.md, bottom = HahoTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.md),
                ) { content() }
            }
        }
    }
}

@Composable
private fun Step(@DrawableRes icon: Int, title: String, body: String, content: @Composable () -> Unit) {
    OnboardingCard {
        StepBody(icon, title, body, Modifier.padding(HahoTheme.spacing.lg), content)
    }
}

@Composable
private fun StepBody(@DrawableRes icon: Int, title: String, body: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
            Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(HahoTheme.dimens.icon))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}
