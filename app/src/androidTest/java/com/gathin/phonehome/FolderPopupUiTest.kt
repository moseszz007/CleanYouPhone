package com.gathin.phonehome

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
    fun folderPopupHasNamePencilAndIconOnlyActionsWithoutCloseButton() {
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
        rule.onNodeWithText("Folder").assertExists()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_rename)).assertExists()
        // The corner X close button was removed: the folder is closed by tapping the empty
        // background / back.
        rule.onNodeWithContentDescription(ctx.getString(R.string.dialog_close)).assertDoesNotExist()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_add_app)).assertExists()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_delete)).assertExists()

        // Pencil opens the rename dialog.
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_rename)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(ctx.getString(R.string.folder_name_title)).assertExists()
        rule.onNodeWithText(ctx.getString(R.string.settings_cancel)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Folder").assertExists()

        // Tapping the empty background (well below the centered grid) closes the folder.
        rule.onNode(isDialog()).performTouchInput { click(Offset(width / 2f, height * 0.85f)) }
        rule.waitForIdle()
        assertTrue(dismissed)
    }
}
