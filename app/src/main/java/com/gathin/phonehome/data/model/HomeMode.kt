package com.gathin.phonehome.data.model

enum class HomeMode(val key: String) {
    DRAWER("drawer"),
    ALL_APPS("all");

    companion object {
        fun fromKey(key: String?): HomeMode = entries.firstOrNull {
            it.key == key || it.name == key
        } ?: DRAWER
    }
}
