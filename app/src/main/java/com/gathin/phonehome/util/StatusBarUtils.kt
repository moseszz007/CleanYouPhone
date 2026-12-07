package com.gathin.phonehome.util

import android.content.Context

object StatusBarUtils {
    fun expandNotifications(context: Context) {
        try {
            val service = context.getSystemService("statusbar")
            val cls = Class.forName("android.app.StatusBarManager")
            val method = cls.getMethod("expandNotificationsPanel")
            method.invoke(service)
        } catch (_: Throwable) {
        }
    }
}