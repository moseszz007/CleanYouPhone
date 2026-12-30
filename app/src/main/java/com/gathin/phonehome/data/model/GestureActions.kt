package com.gathin.phonehome.data.model

object GestureActions {
    const val DRAWER = "drawer"
    const val SEARCH = "search"
    const val NOTIFICATIONS = "notifications"
    const val RECENTS = "recents"
    const val NONE = "none"

    val UP_OPTIONS = listOf(DRAWER, SEARCH, NOTIFICATIONS, RECENTS, NONE)
    val DOWN_OPTIONS = listOf(NOTIFICATIONS, RECENTS, SEARCH, NONE)

    fun normalize(value: String?, fallback: String): String {
        return if (value in UP_OPTIONS || value in DOWN_OPTIONS) value!! else fallback
    }
}
