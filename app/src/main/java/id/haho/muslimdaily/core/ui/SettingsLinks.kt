package id.haho.muslimdaily.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import id.haho.muslimdaily.core.logCatching

/**
 * Opens a page of the phone's settings (or another app). Some phones leave pages out or keep them to
 * themselves; there the main settings open instead, and a tap never crashes the app.
 */
fun Context.startActivitySafely(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        openMainSettings()
    } catch (_: SecurityException) {
        openMainSettings()
    }
}

private fun Context.openMainSettings() {
    logCatching("SettingsLinks") { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
