package dev.seeker.overlay

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import dev.seeker.core.Setup

/**
 * Notification access is optional and used for two things only: finding the
 * active media session (the Now-playing ring) and clearing notifications. The
 * text of a notification is never read or stored.
 */
class SeekerNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        instance = this
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: SeekerNotificationListener? = null

        fun component(context: Context): ComponentName =
            ComponentName(context, SeekerNotificationListener::class.java)

        /** True only while the system has the listener bound. */
        fun isConnected(): Boolean = instance != null

        fun clearAll(): Boolean {
            val service = instance ?: return false
            return runCatching { service.cancelAllNotifications() }.isSuccess
        }
    }
}

/**
 * The active media session, or null when notification access is off or nothing
 * is playing. MediaSessionManager needs a bound notification listener, so this
 * is honest about the permission instead of falling back to guessing.
 */
class MediaSessions(private val context: Context) {

    fun active(): MediaController? {
        if (!Setup.notificationAccess(context)) return null
        val manager = context.getSystemService(MediaSessionManager::class.java) ?: return null
        return runCatching {
            val sessions = manager.getActiveSessions(SeekerNotificationListener.component(context))
            sessions.firstOrNull { it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
        }.getOrNull()
    }
}
