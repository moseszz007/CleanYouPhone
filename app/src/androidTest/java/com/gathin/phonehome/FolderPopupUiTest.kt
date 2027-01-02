package com.gathin.phonehome

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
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

    @Test
    fun folderLongPressWithoutMoveDoesNotRemoveAndPickerSearchFilters() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        var removed: String? = null
        var added: String? = null
        val appA = AppInfo("pkg.a", ".A", "App A", false)
        val appB = AppInfo("pkg.b", ".B", "App B", false)
        val appC = AppInfo("pkg.c", ".C", "App C", false)
        val folder = FolderData("f1", "Folder", listOf(appA.packageName, appB.packageName))
        rule.setContent {
            FolderPopup(
                folder = folder,
                apps = listOf(appA, appB),
                availableApps = listOf(appA, appB, appC),
                onLaunch = {},
                onRemove = { removed = it.label },
                onAdd = { added = it.label },
                onDelete = {},
                onRename = {},
                onDismiss = {}
            )
        }
        rule.waitForIdle()
        // Long press without moving must not remove the app from the folder.
        rule.onNodeWithContentDescription("App A").performTouchInput { longClick() }
        rule.waitForIdle()
        assertNull(removed)
        rule.onNodeWithContentDescription("App A").assertExists()

        // Open the add-app picker, filter by query and add "App C".
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_add_app)).performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextInput("App C")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("App C").performClick()
        rule.waitForIdle()
        assertEquals("App C", added)
    }

    @Test
    fun folderControlsSurviveLargeFontScaleAndSwipeDownOnBackgroundCloses() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        var dismissed = false
        val apps = (1..8).map { AppInfo("pkg.$it", ".A$it", "App $it", false) }
        val folder = FolderData("f1", "Folder", apps.map { it.packageName })
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, fontScale = 1.5f)
            ) {
                FolderPopup(
                    folder = folder,
                    apps = apps,
                    availableApps = apps,
                    onLaunch = {},
                    onRemove = {},
                    onDelete = {},
                    onRename = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        rule.waitForIdle()
        // At fontScale 1.5 the header, rename pencil and bottom bar stay on screen.
        rule.onNodeWithText("Folder").assertIsDisplayed()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_rename)).assertIsDisplayed()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_add_app)).assertIsDisplayed()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_delete)).assertIsDisplayed()

        // Swipe down on the empty background above the centred panel closes the folder.
        rule.onNode(isDialog()).performTouchInput {
            swipe(
                start = Offset(width / 2f, height * 0.09f),
                end = Offset(width / 2f, height * 0.21f),
                durationMillis = 200
            )
        }
        rule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun folderControlsSurviveHugeFontScale() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val apps = (1..8).map { AppInfo("pkg.$it", ".A$it", "App $it", false) }
        val folder = FolderData("f1", "Folder", apps.map { it.packageName })
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, fontScale = 2.0f)
            ) {
                FolderPopup(
                    folder = folder,
                    apps = apps,
                    availableApps = apps,
                    onLaunch = {},
                    onRemove = {},
                    onDelete = {},
                    onRename = {},
                    onDismiss = {}
                )
            }
        }
        rule.waitForIdle()
        // At 200 % font scale the gridded list takes the remaining height: header and footer stay visible.
        rule.onNodeWithText("Folder").assertIsDisplayed()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_rename)).assertIsDisplayed()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_add_app)).assertIsDisplayed()
        rule.onNodeWithContentDescription(ctx.getString(R.string.folder_delete)).assertIsDisplayed()
    }
}
