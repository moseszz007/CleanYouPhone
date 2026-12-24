package com.gathin.phonehome.util

import android.content.Context
import android.util.Log
import com.gathin.phonehome.access.LockAccessibilityService

/**
 * Expands the notification shade on as many Android versions as possible:
 * 1. StatusBarManager reflection (works on older releases / permitted builds).
 * 2. Accessibility service global action (Android 9+, when the service is enabled by the user).
 */
object StatusBarUtils {
    fun expandNotifications(context: Context): Boolean {
        if (expandViaStatusBarManager(context)) return true
        if (LockAccessibilityService.expandNotifications()) return true
        Log.w("StatusBarUtils", "expand failed: no status bar access or accessibility service")
        return false
    }

    private fun expandViaStatusBarManager(context: Context): Boolean {
        val service = context.getSystemService("statusbar") ?: return false
        return try {
            val cls = Class.forName("android.app.StatusBarManager")
            val method = try {
                cls.getMethod("expandNotificationsPanel")
            } catch (_: NoSuchMethodException) {
                cls.getMethod("expandNotificationPanel")
            }
            method.invoke(service)
            true
        } catch (e: Exception) {
            Log.w("StatusBarUtils", "statusbar reflection unavailable", e)
            false
        }
    }
}
