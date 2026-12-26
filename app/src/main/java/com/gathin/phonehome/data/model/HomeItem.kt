package com.gathin.phonehome.data.model

import androidx.compose.runtime.Immutable
import com.gathin.phonehome.data.AppInfo

const val FOLDER_TOKEN_PREFIX = "folder:"

const val GAP_TOKEN_PREFIX = "gap:"

const val WIDGET_TOKEN_PREFIX = "widget:"

/** Bound third-party app widget shown on a home page. Spans are measured in grid cells. */
@Immutable
data class HomeAppWidget(
    val id: Int,
    val provider: String,
    val colSpan: Int = 2,
    val rowSpan: Int = 1
)

@Immutable
sealed interface HomeItem {
    val key: String
    val token: String

    @Immutable
    data class App(val app: AppInfo) : HomeItem {
        override val key: String = "app:" + app.key
        override val token: String = app.packageName
    }

    @Immutable
    data class Folder(val folder: FolderData) : HomeItem {
        override val key: String = FOLDER_TOKEN_PREFIX + folder.id
        override val token: String = FOLDER_TOKEN_PREFIX + folder.id
    }

    @Immutable
    data class Gap(val id: String) : HomeItem {
        override val key: String = GAP_TOKEN_PREFIX + id
        override val token: String = GAP_TOKEN_PREFIX + id
    }

    @Immutable
    data class AppWidget(val widget: HomeAppWidget) : HomeItem {
        override val key: String = WIDGET_TOKEN_PREFIX + widget.id
        override val token: String = WIDGET_TOKEN_PREFIX + widget.id
    }
}
