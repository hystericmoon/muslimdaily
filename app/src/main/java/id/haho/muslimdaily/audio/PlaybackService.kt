package id.haho.muslimdaily.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import id.haho.muslimdaily.MainActivity
import javax.inject.Inject

/**
 * Hosts the media session for background recitation: lock-screen and notification controls,
 * headphone buttons, and screen-off "listen only" memorisation.
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var engine: AudioEngine

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, engine.player())
            .setSessionActivity(openApp)
            .build()
    }

    /**
     * Only this app, the media notification, the system UI and system-trusted controllers (lock
     * screen, headset buttons, the Bluetooth stack) get the session; any other app that tries to
     * connect and control playback is refused.
     */
    @OptIn(UnstableApi::class)
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val current = session ?: return null
        val trusted = controllerInfo.packageName == packageName ||
            current.isMediaNotificationController(controllerInfo) ||
            controllerInfo.packageName == SYSTEM_UI ||
            controllerInfo.isTrusted
        return if (trusted) current else null
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.release()
        session = null
        super.onDestroy()
    }

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"
    }
}
