package com.gathin.phonehome.data.model

import androidx.compose.runtime.Immutable
import com.gathin.phonehome.data.AppInfo

const val FOLDER_TOKEN_PREFIX = "folder:"

const val GAP_TOKEN_PREFIX = "gap:"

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
}
