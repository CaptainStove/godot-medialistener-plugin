package com.scripturetool.medialistener

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.provider.Settings

class MediaNotificationService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        sessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        activeNotifications?.forEach { record(it) }
        sessionManager?.let { manager ->
            try {
                manager.getActiveSessions(ComponentName(this, MediaNotificationService::class.java))
                    .forEach { recordSession(it) }
            } catch (_: SecurityException) {
                // Notification access is required by Android.
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        record(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        EventLog(applicationContext).appendRemoval(sbn.packageName)
    }

    private fun record(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras?.getCharSequence("android.title")?.toString().orEmpty()

        var artist = extras?.getCharSequence("android.text")?.toString().orEmpty()
        var album = ""
        var duration = 0L
        var position = 0L
        var playing = true

        val sessionToken = sbn.notification.extras?.getParcelable<android.media.session.MediaSession.Token>("android.mediaSession")
        if (sessionToken != null) {
            val controller = MediaController(applicationContext, sessionToken)
            val metadata = controller.metadata
            val state = controller.playbackState
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: artist
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
            duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            position = state?.position ?: 0L
            playing = state?.state in setOf(PlaybackState.STATE_PLAYING, PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING)
        }

        EventLog(applicationContext).append(
            packageName = sbn.packageName,
            title = title,
            artist = artist,
            album = album,
            durationMs = duration,
            positionMs = position,
            playing = playing
        )
    }

    private fun recordSession(controller: MediaController) {
        val metadata = controller.metadata
        val state = controller.playbackState
        EventLog(applicationContext).append(
            packageName = controller.packageName,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
            durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            positionMs = state?.position ?: 0L,
            playing = state?.state in setOf(PlaybackState.STATE_PLAYING, PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING)
        )
    }

    companion object {
        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            val component = ComponentName(context, MediaNotificationService::class.java)
            return enabled?.split(":")?.any { ComponentName.unflattenFromString(it) == component } == true
        }

        fun accessSettingsIntent(context: Context): Intent =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                if (Build.VERSION.SDK_INT >= 26) putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
    }
}
