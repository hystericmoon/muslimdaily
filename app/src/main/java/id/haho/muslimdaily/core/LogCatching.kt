package id.haho.muslimdaily.core

import android.util.Log
import kotlin.coroutines.cancellation.CancellationException

/** Like [runCatching], but rethrows cancellation and logs any other failure, so it never vanishes silently. */
inline fun <T> logCatching(tag: String, block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Log.w(tag, e.message ?: e.javaClass.simpleName, e)
        Result.failure(e)
    }
