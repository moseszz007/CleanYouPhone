package com.gathin.phonehome

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.FolderData
import com.gathin.phonehome.ui.components.FolderPopup
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FolderPopupUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun folderPopupHasPencilRenameCloseAndIconOnlyActions() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        var dismissed = false
        val apps = listOf(
            AppInfo("pkg.a", ".A", "App A", false),
            AppInfo("pkg.b", ".B", "App B", false)
        )
        val folder = FolderData("f1", "Folder", apps.map { it.packageName })
        rule.setContent {
            FolderPopup(
                folder = folder,
                apps = apps,
                onLaunch = {},
                onRemove = {},
                onDelete = {},
                onRename = {},
                onDismiss = { dismissed = true },
                availableApps = apps
            )
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_rename)).assertExists()
        rule.onNodeWithContentDescription(ctx.getString(R.string.dialog_close)).assertExists()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_add_app)).assertExists()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_delete)).assertExists()

        // Pencil opens the rename dialog.
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_rename)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(ctx.getString(R.string.folder_name_title)).assertExists()
        rule.onNodeWithText(ctx.getString(R.string.settings_cancel)).performClick()
        rule.waitForIdle()

        rule.onNodeWithContentDescription(ctx.getString(R.string.dialog_close)).performClick()
        rule.waitForIdle()
        assertTrue(dismissed)
    }
}
