package com.gathin.phonehome.util

import android.content.Context
import android.util.Log

object StatusBarUtils {
    fun expandNotifications(context: Context): Boolean {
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
            Log.w("StatusBarUtils", "expand failed", e)
            false
        }
    }
}
