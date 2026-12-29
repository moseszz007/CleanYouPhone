package com.gathin.phonehome.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.gathin.phonehome.data.model.NotificationBadgeRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationBadges {
    private val _badges = MutableStateFlow<Map<String, Int>>(emptyMap())
    val badges: StateFlow<Map<String, Int>> = _badges.asStateFlow()

    fun updateFrom(service: NotificationListenerService) {
        val active: Array<StatusBarNotification>? = try {
            service.activeNotifications
        } catch (e: Exception) {
            null
        }
        if (active == null) {
            _badges.value = emptyMap()
            return
        }
        val entries = ArrayList<Pair<String, Int>>(active.size)
        for (sbn in active) {
            val pkg = sbn.packageName ?: continue
            val notification = sbn.notification ?: continue
            entries += pkg to notification.flags
        }
        _badges.value = NotificationBadgeRules.badges(entries, service.packageName)
    }

    fun clear() {
        _badges.value = emptyMap()
    }
}

class LauncherNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected.set(true)
        refresh()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        connected.set(false)
        NotificationBadges.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refresh()
    }

    private fun refresh() {
        runCatching { NotificationBadges.updateFrom(this) }
    }

    companion object {
        private val connected = java.util.concurrent.atomic.AtomicBoolean(false)

        fun requestRebind(context: Context) {
            // Avoid binder churn on every resume when the listener is already connected.
            if (connected.get()) return
            runCatching {
                val component = ComponentName(context, LauncherNotificationListener::class.java)
                requestRebind(component)
            }
        }
    }
}
