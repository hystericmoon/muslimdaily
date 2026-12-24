package id.haho.muslimdaily.core.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class SettingsLinksTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test fun `a page this phone lacks never crashes the app`() {
        shadowOf(app).checkActivities(true) // startActivity throws for anything not installed
        app.startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }

    @Test fun `a page the phone has opens`() {
        app.startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        assertEquals(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }
}
