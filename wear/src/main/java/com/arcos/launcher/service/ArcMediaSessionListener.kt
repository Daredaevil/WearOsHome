package com.arcos.launcher.service

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ArcMediaSessionListener : NotificationListenerService() {
    
    companion object {
        private val _activeSessions = MutableStateFlow<Map<String, MediaController>>(emptyMap())
        val activeSessions: StateFlow<Map<String, MediaController>> = _activeSessions

        fun isPermissionGranted(context: Context): Boolean {
            val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
            return enabledPackages.contains(context.packageName)
        }
    }

    private lateinit var sessionManager: MediaSessionManager

    override fun onCreate() {
        super.onCreate()
        sessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        updateActiveSessions()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        updateActiveSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        updateActiveSessions()
    }

    private fun updateActiveSessions() {
        val controllers = sessionManager.getActiveSessions(ComponentName(this, ArcMediaSessionListener::class.java))
        _activeSessions.value = controllers.associateBy { it.packageName }
    }
}
