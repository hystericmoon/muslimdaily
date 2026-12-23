package id.haho.muslimdaily.update

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import id.haho.muslimdaily.notifications.Notifier
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/** The daily background check of sideload builds, see [UpdateCheckScheduler]. */
@HiltWorker
class UpdateCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: UpdateRepository,
    private val notifier: Notifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!backgroundCheckWanted(repository.enabled, repository.autoCheck, repository.notifyUpdates)) return Result.success()
        return try {
            val found = repository.check(background = true)
            // The switches again: they may have been turned off while the request ran.
            val wanted = backgroundCheckWanted(repository.enabled, repository.autoCheck, repository.notifyUpdates)
            if (found != null && shouldNotify(found.version, repository.notifiedVersion, wanted && notifier.canPostUpdate())) {
                if (notifier.updateAvailable(found.version)) repository.notifiedVersion = found.version
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            if (retryBackgroundCheck(runAttemptCount)) Result.retry() else Result.success()
        } catch (e: Exception) {
            Log.w(NAME, "Update check failed: ${e.javaClass.simpleName}")
            Result.success()
        }
    }

    companion object {
        const val NAME = "check-for-update"
    }
}
