package com.gathin.phonehome.data

import androidx.compose.runtime.Immutable

@Immutable
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isSystem: Boolean,
    /** android.content.pm.ApplicationInfo.category (0 / -1 = undefined). */
    val category: Int = 0
) {
    val key: String = "$packageName/$activityName"
}
