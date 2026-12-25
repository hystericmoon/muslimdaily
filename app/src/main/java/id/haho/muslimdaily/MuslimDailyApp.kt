package id.haho.muslimdaily

import id.haho.muslimdaily.core.logCatching
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import id.haho.muslimdaily.core.diagnostics.CrashLog
import id.haho.muslimdaily.core.ui.AppLanguage
import id.haho.muslimdaily.data.location.LocationRepository
import id.haho.muslimdaily.notifications.ReminderSync
import id.haho.muslimdaily.update.UpdateCheckScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import id.haho.muslimdaily.data.myset.SetsToRoutines
import javax.inject.Inject

@HiltAndroidApp
class MuslimDailyApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var reminderSync: ReminderSync
    @Inject lateinit var locations: LocationRepository
    @Inject lateinit var setsToRoutines: SetsToRoutines
    @Inject lateinit var updateChecks: UpdateCheckScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        AppLanguage.onAppStart(this)
        reminderSync.start()
        appScope.launch {
            logCatching(TAG) { locations.backfillElevation() }
            // Occasions customised with the removed Sesuaikan become routines (once).
            logCatching(TAG) { setsToRoutines.run() }
            logCatching(TAG) { updateChecks.sync() }
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLanguage.onConfigurationChanged(this)
    }

    private companion object { const val TAG = "MuslimDailyApp" }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
