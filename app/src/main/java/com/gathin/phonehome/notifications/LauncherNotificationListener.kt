package com.gathin.phonehome.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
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
        val map = HashMap<String, Int>()
        for (sbn in active) {
            val pkg = sbn.packageName ?: continue
            if (pkg == service.packageName) continue
            val notification = sbn.notification ?: continue
            if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) continue
            if ((notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) continue
            map[pkg] = (map[pkg] ?: 0) + 1
        }
        _badges.value = map
    }

    fun clear() {
        _badges.value = emptyMap()
    }
}

class LauncherNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        refresh()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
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
        fun requestRebind(context: Context) {
            runCatching {
                val component = ComponentName(context, LauncherNotificationListener::class.java)
                requestRebind(component)
            }
        }
    }
}
