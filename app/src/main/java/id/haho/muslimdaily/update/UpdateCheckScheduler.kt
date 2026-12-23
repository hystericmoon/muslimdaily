package id.haho.muslimdaily.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import id.haho.muslimdaily.BuildConfig
import id.haho.muslimdaily.notifications.Notifier
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the daily background check and its notification in step with the two switches. Does
 * nothing in builds without the updater.
 */
@Singleton
class UpdateCheckScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: UpdateRepository,
    private val notifier: Notifier,
) {
    /** Called on app start and whenever either switch changes. */
    fun sync() {
        if (!repository.enabled) return
        val work = WorkManager.getInstance(context)
        if (backgroundCheckWanted(repository.enabled, repository.autoCheck, repository.notifyUpdates)) {
            work.enqueueUniquePeriodicWork(
                UpdateCheckWorker.NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build(),
            )
            val notified = repository.notifiedVersion
            if (notified != null && isInstalled(notified, BuildConfig.VERSION_NAME)) notifier.cancelUpdate()
        } else {
            work.cancelUniqueWork(UpdateCheckWorker.NAME)
            notifier.cancelUpdate()
        }
    }

    /** [version] was shown in the app: no notification for it, and none left showing. */
    fun markSeen(version: String) {
        repository.notifiedVersion = version
        notifier.cancelUpdate()
    }
}
