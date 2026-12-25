package id.haho.muslimdaily.notifications

import id.haho.muslimdaily.core.logCatching
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.widget.GlanceRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import id.haho.muslimdaily.core.ui.AppLanguage
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reschedules reminders whenever something they depend on changes: reminder toggles, location
 * (including a new GPS fix), calculation method or offsets. Redraws widgets and the lock-screen
 * notification when what they show changes.
 */
@Singleton
class ReminderSync @Inject constructor(
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val notifier: Notifier,
    private val glance: GlanceRefresher,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start() {
        // Again after a language switch: the channels' names in the system settings follow it.
        scope.launch { AppLanguage.applied.collect { logCatching("ReminderSync") { notifier.createChannels() } } }
        notifier.createChannels()
        scope.launch {
            settings.settings
                .map { listOf(it.reminders, it.location, it.calculation, it.hijri) }
                .distinctUntilChanged()
                .collect { logCatching("ReminderSync") { scheduler.rescheduleAll() } }
        }
        scope.launch {
            // Everything the widgets and the lock-screen notification draw.
            combine(settings.settings, AppLanguage.applied) { it, language ->
                listOf(language, it.location, it.calculation, it.iqamahOffsets, it.colorTheme, it.themeMode, it.reminders.nextPrayerOngoing, it.hijri, it.widgetOpacity, it.widgetTextMode, it.widgetBigNumber, it.masjidArt)
            }
                .distinctUntilChanged()
                .collect { logCatching("ReminderSync") { glance.refresh() } }
        }
    }
}
