package id.haho.muslimdaily.update

/** The background check runs only for someone who can be told about what it finds. */
internal fun backgroundCheckWanted(enabled: Boolean, autoCheck: Boolean, notify: Boolean): Boolean =
    enabled && autoCheck && notify

/** One notification for each new version: none for one already notified or seen in the app. */
internal fun shouldNotify(found: String?, notified: String?, allowed: Boolean): Boolean =
    found != null && found != notified && allowed

/** After a failed background check: up to three attempts in all, then wait for the next day. */
internal fun retryBackgroundCheck(runAttemptCount: Int): Boolean = runAttemptCount < 2

/** A notification about [notified] is out of date once that version (or a later one) is installed. */
internal fun isInstalled(notified: String, installed: String): Boolean = !Versions.isNewer(notified, installed)
