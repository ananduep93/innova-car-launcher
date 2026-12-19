package com.ananduep.sportlauncher.media

import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat

/**
 * Exists only so Android lets us read media sessions (MediaSessionManager.getActiveSessions needs an
 * enabled notification listener). It never reads, stores or shows notifications: none of the
 * notification callbacks are overridden.
 */
class MediaListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        connected = true
        onChange?.invoke()
    }

    override fun onListenerDisconnected() {
        connected = false
        onChange?.invoke()
        // Android may unbind us (low memory, update). Ask to be bound again; harmless if access is off.
        try {
            requestRebind(component(this))
        } catch (_: Throwable) {
        }
    }

    companion object {
        @Volatile
        var connected = false
            private set

        /** Set by [NowPlayingTracker] while the home screen is visible. Called on the main thread. */
        @Volatile
        var onChange: (() -> Unit)? = null

        fun component(context: Context) = ComponentName(context, MediaListenerService::class.java)

        /** True when the user has switched on Notification access for Sport Launcher. */
        fun hasAccess(context: Context): Boolean = try {
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        } catch (_: Throwable) {
            false
        }
    }
}
