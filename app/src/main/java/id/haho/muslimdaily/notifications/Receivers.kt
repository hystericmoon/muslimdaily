package id.haho.muslimdaily.notifications

import id.haho.muslimdaily.core.logCatching
import id.haho.muslimdaily.data.settings.zone
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.AndroidEntryPoint
import id.haho.muslimdaily.core.diagnostics.ReminderLog
import id.haho.muslimdaily.core.diagnostics.WidgetLog
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.designsystem.component.bidiIsolate
import id.haho.muslimdaily.core.model.Prayer
import id.haho.muslimdaily.data.review.ReviewRepository
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Clock
import id.haho.muslimdaily.domain.fasting.FastingCalendar
import id.haho.muslimdaily.domain.fasting.IslamicDates
import id.haho.muslimdaily.domain.prayer.PrayerSnapshots
import id.haho.muslimdaily.domain.ramadan.RamadanPrep
import id.haho.muslimdaily.feature.fasting.labelRes
import id.haho.muslimdaily.feature.fasting.occasionLabelRes
import id.haho.muslimdaily.widget.GlanceRefresher
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

private const val TAG = "Receivers"

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** Whatever goes wrong with one reminder, the next ones are still set. */
internal suspend fun deliverThenReplan(deliver: suspend () -> Unit, replan: suspend () -> Unit) {
    logCatching(TAG) { deliver() }
    logCatching(TAG) { replan() }
}

/** Fires a reminder, then points the alarm at the next occurrence. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var reviews: ReviewRepository
    @Inject lateinit var calculator: PrayerCalculator
    @Inject lateinit var clock: Clock
    @Inject lateinit var glance: GlanceRefresher
    @Inject lateinit var silencer: PrayerSilencer

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_REMINDER) return
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE)?.let { runCatching { ReminderType.valueOf(it) }.getOrNull() } ?: return
        val silent = intent.getBooleanExtra(ReminderScheduler.EXTRA_SILENT, false)
        val due = intent.getLongExtra(ReminderScheduler.EXTRA_DUE, 0L)
        if (type == ReminderType.REFRESH && due > 0) {
            WidgetLog.prayer(context, Instant.ofEpochMilli(due), Instant.now(clock))
        } else if (due > 0) {
            ReminderLog.record(
                context,
                ReminderLog.Entry(type.name, Instant.ofEpochMilli(due), Instant.now(clock), scheduler.canScheduleExact()),
            )
        }
        val pending = goAsync()
        receiverScope.launch {
            try {
                deliverThenReplan({ deliver(context, type, silent, due) }, scheduler::rescheduleAll)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun deliver(context: Context, type: ReminderType, silent: Boolean, due: Long) {
        val s = settings.current()
        val location = s.location
        val zone = location.zone()
        val now = Instant.now(clock)
        val today = now.atZone(zone).toLocalDate()
        if (type == ReminderType.REFRESH) {
            glance.refresh()
            return
        }
        if (type == ReminderType.SILENCE_START) {
            // A late alarm (Doze, inexact fallback) that lands after the window has nothing to silence.
            val late = due > 0 && Duration.between(Instant.ofEpochMilli(due), now).toMinutes() >= s.reminders.silenceMinutes
            if (!late) silencer.start()
            return
        }
        if (type == ReminderType.SILENCE_END) {
            silencer.reconcile()
            return
        }
        if (type == ReminderType.PRE_PRAYER) {
            val snapshot = PrayerSnapshots.at(now, s, calculator) ?: return
            val minutes = Duration.between(now, snapshot.next.time).toMinutes().toInt() + 1
            // A late alarm (Doze, inexact fallback) that lands after the prayer has nothing to say.
            if (minutes > s.reminders.mosqueBeforeMinutes + 5) return
            notifier.prePrayer(snapshot.next.prayer, snapshot.next.time, snapshot.zone, minutes.coerceAtMost(s.reminders.mosqueBeforeMinutes), DateFormat.is24HourFormat(context))
            return
        }
        if (type == ReminderType.SUHUR || type == ReminderType.IFTAR) {
            val suhur = type == ReminderType.SUHUR
            // Where Subuh is soon after midnight, the sahur reminder comes the evening before.
            val (date, at) = listOf(today, today.plusDays(1)).firstNotNullOfOrNull { d ->
                val schedule = location?.let { calculator.schedule(d, it.latitude, it.longitude, zone, s.calculation, it.elevation) }
                schedule?.let { if (suhur) it.fajr else it.maghrib }?.takeIf(now::isBefore)?.let { d to it }
            } ?: return
            val day = RamadanPrep.day(date, s.hijri) ?: return
            val minutes = ((Duration.between(now, at).seconds + 59) / 60).toInt()
            // A late alarm (Doze, inexact fallback) after sahur ended or after Maghrib has nothing to say.
            if (minutes > (if (suhur) s.reminders.suhurMinutes else s.reminders.iftarMinutes) + 1) return
            notifier.ramadan(type, at, zone, minutes, day, DateFormat.is24HourFormat(context))
            return
        }
        val prayer = type.prayer
        if (prayer != null && location != null) {
            val schedule = calculator.schedule(today, location.latitude, location.longitude, zone, s.calculation, location.elevation)
            val shown = if (prayer == Prayer.DHUHR && today.dayOfWeek == DayOfWeek.FRIDAY) {
                Prayer.JUMUAH
            } else {
                prayer
            }
            notifier.adhan(shown, schedule.time(prayer), zone, bidiIsolate(location.name), silent, DateFormat.is24HourFormat(context))
            return
        }
        val text = when (type) {
            ReminderType.MORNING_ADHKAR -> context.getString(R.string.notif_morning_text)
            ReminderType.EVENING_ADHKAR -> context.getString(R.string.notif_evening_text)
            ReminderType.BEFORE_SLEEP -> context.getString(R.string.notif_sleep_text)
            ReminderType.FRIDAY -> context.getString(R.string.notif_friday_text)
            ReminderType.FASTING -> {
                val tomorrow = FastingCalendar.day(today.plusDays(1), s.hijri)
                val kinds = tomorrow.sunnah(s.reminders.fastingWeekly)
                if (kinds.isEmpty()) return
                val names = kinds.joinToString(", ") { context.getString(it.labelRes()) }
                val fajr = location?.let {
                    calculator.schedule(tomorrow.date, it.latitude, it.longitude, zone, s.calculation, it.elevation).fajr
                }
                if (fajr != null) {
                    context.getString(R.string.notif_fasting_text_fajr, names, id.haho.muslimdaily.core.ui.TimeFormatter(DateFormat.is24HourFormat(context)).format(fajr, zone))
                } else {
                    context.getString(R.string.notif_fasting_text, names)
                }
            }
            ReminderType.ISLAMIC_DATE -> {
                val tomorrow = IslamicDates.on(today.plusDays(1), s.hijri) ?: return
                val months = context.resources.getStringArray(R.array.hijri_months)
                val hijri = context.getString(R.string.hijri_date, tomorrow.hijri.day, months[(tomorrow.hijri.month - 1).coerceIn(0, 11)], tomorrow.hijri.year)
                context.getString(if (tomorrow.estimated) R.string.notif_islamic_text_estimated else R.string.notif_islamic_text, context.getString(tomorrow.occasion.occasionLabelRes()), hijri)
            }
            ReminderType.REVIEW -> {
                val due = reviews.dueCountOnce(today)
                if (due == 0) return // Only remind when something is due.
                context.resources.getQuantityString(R.plurals.memorize_review_due, due, due)
            }
            else -> return
        }
        notifier.reminder(type, text)
    }
}

/** Re-plans every alarm after reboot, clock or time-zone changes, app update and permission changes. */
@AndroidEntryPoint
class SystemEventsReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var glance: GlanceRefresher

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        val pending = goAsync()
        receiverScope.launch {
            try {
                logCatching(TAG) { scheduler.rescheduleAll() }
                logCatching(TAG) { glance.refresh() }
            } finally {
                pending.finish()
            }
        }
    }
}

private val HANDLED = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
)

@HiltWorker
class RescheduleWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val scheduler: ReminderScheduler,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        scheduler.rescheduleAll()
        return Result.success()
    }

    companion object {
        const val NAME = "reschedule-reminders"
    }
}
