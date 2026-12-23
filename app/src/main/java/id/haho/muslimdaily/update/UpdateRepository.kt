package id.haho.muslimdaily.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import id.haho.muslimdaily.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

/**
 * Sideload updater: checks GitHub Releases for a newer APK, downloads it to the cache and hands it
 * to the system installer. Only active when [BuildConfig.SELF_UPDATE] is true (debug / sideload
 * builds); store builds have no INTERNET permission and never call this.
 */
@Singleton
class UpdateRepository @Inject constructor(@param:ApplicationContext private val context: Context) {

    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)

    val enabled: Boolean get() = BuildConfig.SELF_UPDATE && BuildConfig.UPDATE_REPO.isNotBlank()

    var autoCheck: Boolean
        get() = prefs.getBoolean(KEY_AUTO, true)
        set(value) = prefs.edit { putBoolean(KEY_AUTO, value) }

    /** Beta: pre-releases too. Testers opt in; everyone else stays on final releases. */
    var betaChannel: Boolean
        get() = prefs.getBoolean(KEY_BETA, Versions.isPreRelease(BuildConfig.VERSION_NAME))
        set(value) = prefs.edit { putBoolean(KEY_BETA, value) }

    var lastCheckMillis: Long
        get() = prefs.getLong(KEY_LAST, 0L)
        private set(value) = prefs.edit { putLong(KEY_LAST, value) }

    /** "Notify me": a background check posts one notification for each new version. */
    var notifyUpdates: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY, true)
        set(value) = prefs.edit { putBoolean(KEY_NOTIFY, value) }

    /**
     * Kept apart from [lastCheckMillis]: a background check must not make the start-up check
     * "not due", or the in-app message would never appear.
     */
    private var lastBackgroundCheckMillis: Long
        get() = prefs.getLong(KEY_LAST_BACKGROUND, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_BACKGROUND, value) }

    /** What "Last checked" shows: the later of the two kinds of check. */
    val lastShownCheckMillis: Long get() = maxOf(lastCheckMillis, lastBackgroundCheckMillis)

    /** The newest version the reader has been told about, by notification or in the app. */
    var notifiedVersion: String?
        get() = prefs.getString(KEY_NOTIFIED, null)
        set(value) = prefs.edit { putString(KEY_NOTIFIED, value) }

    internal fun recordCheck(nowMillis: Long, background: Boolean) {
        if (background) lastBackgroundCheckMillis = nowMillis else lastCheckMillis = nowMillis
    }

    fun isAutoCheckDue(nowMillis: Long): Boolean =
        enabled && autoCheck && nowMillis - lastCheckMillis >= AUTO_INTERVAL_MS

    /** Returns the newer release, or null when up to date. Throws [IOException] when offline. */
    suspend fun check(
        nowMillis: Long = System.currentTimeMillis(),
        background: Boolean = false,
    ): AvailableUpdate? = withContext(Dispatchers.IO) {
        val beta = betaChannel
        val url = URL(
            "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/" +
                if (beta) "releases?per_page=$BETA_PAGE" else "releases/latest",
        )
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Adwam/${BuildConfig.VERSION_NAME}")
        }
        try {
            when (conn.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    recordCheck(nowMillis, background)
                    if (beta) parseNewestRelease(body, BuildConfig.VERSION_NAME) else parseLatestRelease(body, BuildConfig.VERSION_NAME)
                }
                // No release published yet.
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    recordCheck(nowMillis, background)
                    null
                }
                else -> throw IOException("HTTP ${conn.responseCode}")
            }
        } finally {
            conn.disconnect()
        }
    }

    /** Downloads the APK, reporting progress 0..1 (or -1 when the size is unknown). */
    suspend fun download(update: AvailableUpdate, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "muslimdaily-${update.version}.apk")
        val partial = File(dir, target.name + ".part")
        val conn = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Adwam/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: update.sizeBytes
            if (total > MAX_APK_BYTES) throw IOException("Update too large")
            val sha = MessageDigest.getInstance("SHA-256")
            conn.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        sha.update(buffer, 0, n)
                        read += n
                        if (read > MAX_APK_BYTES) throw IOException("Update too large")
                        onProgress(if (total > 0) (read.toFloat() / total).coerceIn(0f, 1f) else -1f)
                    }
                }
            }
            if (total > 0 && partial.length() != total) throw IOException("Incomplete download")
            if (!digestAccepted(update.sha256, sha.digest().toHex())) throw IOException("Download does not match the release")
            verifyApk(partial)
            if (!partial.renameTo(target)) throw IOException("Could not save update")
            target
        } catch (e: Exception) {
            partial.delete()
            target.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }

    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Opens the "install unknown apps" setting for this app. */
    fun installPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Checks the download before the installer sees it: it must be this app (same package) and
     * carry this app's current signing key, directly or through key rotation (docs/release.md,
     * "Sideload signing key"). The system installer checks the signature again.
     */
    @Suppress("DEPRECATION")
    private fun verifyApk(apk: File) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archive = pm.getPackageArchiveInfo(apk.path, flags) ?: throw IOException("Not an APK")
        if (archive.packageName != context.packageName) throw IOException("Update is for another app")
        val installed = pm.getPackageInfo(context.packageName, flags)
        if (!signerAccepted(signers(installed, withHistory = false), signers(archive, withHistory = true))) {
            throw IOException("Update is not signed with this app's key")
        }
    }

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo, withHistory: Boolean): Set<String> {
        val certs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = info.signingInfo ?: return emptySet()
            val current = signing.apkContentsSigners.orEmpty().toList()
            if (withHistory && !signing.hasMultipleSigners()) {
                current + signing.signingCertificateHistory.orEmpty()
            } else {
                current
            }
        } else {
            info.signatures.orEmpty().toList()
        }
        return certs.map { cert ->
            MessageDigest.getInstance("SHA-256").digest(cert.toByteArray()).toHex()
        }.toSet()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    /** The system installer verifies the signature once more before replacing this app. */
    fun installIntent(apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private companion object {
        const val KEY_AUTO = "auto_check"
        const val KEY_BETA = "beta_channel"
        const val BETA_PAGE = 15
        const val KEY_LAST = "last_check"
        const val KEY_NOTIFY = "notify_updates"
        const val KEY_LAST_BACKGROUND = "last_background_check"
        const val KEY_NOTIFIED = "notified_version"
        const val TIMEOUT_MS = 15_000
        const val MAX_APK_BYTES = 200L * 1024 * 1024
        const val AUTO_INTERVAL_MS = 20L * 60 * 60 * 1000
    }
}
