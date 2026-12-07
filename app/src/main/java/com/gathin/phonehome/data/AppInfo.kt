package com.gathin.phonehome.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap,
    val isSystem: Boolean
) {
    val key: String = "$packageName/$activityName"
}
