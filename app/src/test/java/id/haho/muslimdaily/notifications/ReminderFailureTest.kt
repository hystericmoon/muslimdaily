package id.haho.muslimdaily.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.testing.WorkManagerTestInitHelper
import id.haho.muslimdaily.core.model.FIVE_PRAYERS
import id.haho.muslimdaily.data.settings.AdhanMode
import id.haho.muslimdaily.data.settings.SettingsRepository
import id.haho.muslimdaily.domain.prayer.PrayerCalculator
import id.haho.muslimdaily.feature.today.TodayPreviewData
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** One failing reminder must never stop the next ones from being set. */
@RunWith(AndroidJUnit4::class)
@Config(shadows = [RefusingAlarmManager::class])
class ReminderFailureTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings = SettingsRepository(context)
    private val clock = Clock.fixed(Instant.parse("2026-10-21T05:00:00Z"), ZoneOffset.UTC)
    private val silence = context.getSharedPreferences("prayer_silence", Context.MODE_PRIVATE)
    private val scheduler = ReminderScheduler(context, settings, PrayerCalculator(), clock, PrayerSilencer(context, settings, clock))

    @Before fun setUp() = runTest {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        settings.restore(emptyMap())
        settings.update {
            setLocation(TodayPreviewData.settings.location!!)
            FIVE_PRAYERS.forEach { setAdhan(it, AdhanMode.SOUND) }
        }
    }

    @After fun tearDown() {
        RefusingAlarmManager.refused = null
        silence.edit(commit = true) { clear() }
    }

    private fun alarmsSet(): Set<String?> =
        shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
            .map { shadowOf(it.operation).savedIntent.getStringExtra(ReminderScheduler.EXTRA_TYPE) }.toSet()

    @Test fun `an alarm the system refuses does not stop the others`() = runTest {
        scheduler.rescheduleAll()
        val all = alarmsSet()
        assertTrue(all.size >= 6, "$all")
        for (type in all) {
            all.forEach { name -> cancel(name!!) }
            RefusingAlarmManager.refused = type
            scheduler.rescheduleAll()
            assertEquals(all - type, alarmsSet(), "refused: $type")
        }
    }

    @Test fun `a damaged silence state does not stop the reminders`() = runTest {
        scheduler.rescheduleAll()
        val all = alarmsSet()
        all.forEach { cancel(it!!) }
        silence.edit(commit = true) { putString("end_millis", "damaged") }
        scheduler.rescheduleAll()
        assertEquals(all, alarmsSet())
    }

    @Test fun `a reminder that fails to show is followed by the next plan`() = runTest {
        var planned = false
        deliverThenReplan({ error("cannot show") }, { planned = true })
        assertTrue(planned)
    }

    private fun cancel(type: String) {
        val manager = context.getSystemService(AlarmManager::class.java)
        shadowOf(manager).scheduledAlarms.mapNotNull { it.operation }
            .filter { shadowOf(it).savedIntent.getStringExtra(ReminderScheduler.EXTRA_TYPE) == type }
            .forEach { manager.cancel(it) }
    }
}

/** The system's alarm clock, refusing one type of reminder. */
@Implements(AlarmManager::class)
class RefusingAlarmManager : ShadowAlarmManager() {
    @Implementation
    override fun setExactAndAllowWhileIdle(type: Int, triggerAtMs: Long, operation: PendingIntent) {
        val reminder = shadowOf(operation).savedIntent.getStringExtra(ReminderScheduler.EXTRA_TYPE)
        check(reminder != refused) { "Maximum limit of concurrent alarms 500 reached" }
        super.setExactAndAllowWhileIdle(type, triggerAtMs, operation)
    }

    companion object {
        var refused: String? = null
    }
}
