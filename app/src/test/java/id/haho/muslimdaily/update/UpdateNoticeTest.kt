package id.haho.muslimdaily.update

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.haho.muslimdaily.notifications.Notifier
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class UpdateNoticeTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)

    /** Android 13 and up post nothing without it. */
    @Before fun allowNotifications() =
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    @Test fun checksInTheBackgroundOnlyWithEverythingOn() {
        assertTrue(backgroundCheckWanted(enabled = true, autoCheck = true, notify = true))
        assertFalse(backgroundCheckWanted(enabled = false, autoCheck = true, notify = true))
        assertFalse(backgroundCheckWanted(enabled = true, autoCheck = false, notify = true))
        assertFalse(backgroundCheckWanted(enabled = true, autoCheck = true, notify = false))
    }

    @Test fun notifiesOnceForEachNewVersion() {
        assertTrue(shouldNotify(found = "1.40.0", notified = null, allowed = true))
        assertTrue(shouldNotify(found = "1.40.0", notified = "1.39.1", allowed = true))
        assertFalse(shouldNotify(found = "1.40.0", notified = "1.40.0", allowed = true))
        assertFalse(shouldNotify(found = null, notified = null, allowed = true))
        assertFalse(shouldNotify(found = "1.40.0", notified = null, allowed = false))
    }

    @Test fun retriesTwiceThenWaits() {
        assertEquals(listOf(true, true, false, false), (0..3).map(::retryBackgroundCheck))
    }

    @Test fun installedVersionsAreOutOfDate() {
        assertTrue(isInstalled("1.40.0", "1.40.0"))
        assertTrue(isInstalled("1.40.0", "1.41.0"))
        assertFalse(isInstalled("1.40.0", "1.39.0"))
    }

    @Test fun backgroundCheckLeavesTheStartUpCheckDue() {
        val repository = UpdateRepository(context)
        val now = 100L * 24 * 60 * 60 * 1000
        repository.recordCheck(now, background = true)
        assertTrue(repository.isAutoCheckDue(now))
        assertEquals(now, repository.lastShownCheckMillis)
        repository.recordCheck(now + 1, background = false)
        assertFalse(repository.isAutoCheckDue(now + 1))
        assertEquals(now + 1, repository.lastShownCheckMillis)
    }

    @Test fun postsOneSilentNotificationAndCancelsIt() {
        val notifier = Notifier(context).apply { createChannels() }
        assertEquals(NotificationManager.IMPORTANCE_LOW, manager.getNotificationChannel(Notifier.CHANNEL_UPDATES).importance)
        assertTrue(notifier.updateAvailable("1.40.0"))
        val posted = shadowOf(manager).allNotifications.single()
        assertEquals(null, posted.actions)
        notifier.cancelUpdate()
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test fun nothingIsPostedWhenBlocked() {
        val notifier = Notifier(context).apply { createChannels() }
        shadowOf(manager).setNotificationsEnabled(false)
        assertFalse(notifier.updateAvailable("1.40.0"))
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }
}
