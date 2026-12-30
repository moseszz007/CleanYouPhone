package com.gathin.phonehome

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.data.model.HomeItem
import com.gathin.phonehome.ui.components.EditSelectionState
import com.gathin.phonehome.ui.components.HomeGrid
import com.gathin.phonehome.ui.components.LocalEditSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeGridUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val appA = AppInfo("pkg.a", ".A", "App A", false)
    private val appB = AppInfo("pkg.b", ".B", "App B", false)

    @Test
    fun editModeDragSwapsIconsAndReportsNewOrder() {
        var reported: List<String>? = null
        rule.setContent {
            HomeGrid(
                items = listOf(HomeItem.App(appA), HomeItem.App(appB)),
                allApps = listOf(appA, appB),
                columns = 4,
                rows = 4,
                page = 0,
                pageCount = 1,
                reorderMode = true,
                onLaunch = {},
                onLongPress = { _, _ -> },
                onRemove = {},
                onOpenFolder = {},
                onDeleteFolder = {},
                onReorder = { reported = it },
                onDoneReorder = {},
                onSwipeUp = {},
                onSwipeDown = {}
            )
        }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val a = rule.onNodeWithContentDescription("App A").fetchSemanticsNode().boundsInRoot
        val b = rule.onNodeWithContentDescription("App B").fetchSemanticsNode().boundsInRoot
        val aCenter = Offset(a.center.x - root.left, a.center.y - root.top)
        val bCenter = Offset(b.center.x - root.left, b.center.y - root.top)

        rule.onRoot().performTouchInput {
            down(aCenter)
            moveTo(Offset(aCenter.x + 40f, aCenter.y))
            moveTo(bCenter)
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf("pkg.b", "pkg.a"), reported)
    }

    @Test
    fun normalLongPressOpensAppActions() {
        var longPressed: String? = null
        rule.setContent {
            HomeGrid(
                items = listOf(HomeItem.App(appA)),
                allApps = listOf(appA),
                columns = 4,
                rows = 4,
                page = 0,
                pageCount = 1,
                reorderMode = false,
                onLaunch = {},
                onLongPress = { app, _ -> longPressed = app.label },
                onRemove = {},
                onOpenFolder = {},
                onDeleteFolder = {},
                onReorder = {},
                onDoneReorder = {},
                onSwipeUp = {},
                onSwipeDown = {}
            )
        }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val a = rule.onNodeWithContentDescription("App A").fetchSemanticsNode().boundsInRoot
        val aCenter = Offset(a.center.x - root.left, a.center.y - root.top)
        rule.onRoot().performTouchInput { longClick(aCenter) }
        rule.waitForIdle()
        assertEquals("App A", longPressed)
    }

    @Test
    fun emptyLongPressOpensMenuEvenWhenDesktopLocked() {
        var pressed = false
        rule.setContent {
            HomeGrid(
                items = listOf(HomeItem.App(appA)),
                allApps = listOf(appA),
                columns = 4,
                rows = 4,
                page = 0,
                pageCount = 1,
                editingLocked = true,
                onLaunch = {},
                onLongPress = { _, _ -> },
                onRemove = {},
                onOpenFolder = {},
                onDeleteFolder = {},
                onReorder = {},
                onDoneReorder = {},
                onSwipeUp = {},
                onSwipeDown = {},
                onEmptyLongPress = { pressed = true }
            )
        }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val a = rule.onNodeWithContentDescription("App A").fetchSemanticsNode().boundsInRoot
        val emptyCell = Offset(root.width * 0.8f, a.center.y - root.top)
        rule.onRoot().performTouchInput { longClick(emptyCell) }
        rule.waitForIdle()
        assertEquals(true, pressed)
    }

    @Test
    fun editModeTapTogglesAppMultiSelection() {
        var selected by mutableStateOf(setOf<String>())
        var launched = false
        rule.setContent {
            CompositionLocalProvider(
                LocalEditSelection provides EditSelectionState(
                    selected = selected,
                    toggle = { app ->
                        selected = if (app.packageName in selected) selected - app.packageName
                        else selected + app.packageName
                    }
                )
            ) {
                HomeGrid(
                    items = listOf(HomeItem.App(appA), HomeItem.App(appB)),
                    allApps = listOf(appA, appB),
                    columns = 4,
                    rows = 4,
                    page = 0,
                    pageCount = 1,
                    reorderMode = true,
                    onLaunch = { launched = true },
                    onLongPress = { _, _ -> },
                    onRemove = {},
                    onOpenFolder = {},
                    onDeleteFolder = {},
                    onReorder = {},
                    onDoneReorder = {},
                    onSwipeUp = {},
                    onSwipeDown = {}
                )
            }
        }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val a = rule.onNodeWithContentDescription("App A").fetchSemanticsNode().boundsInRoot
        val b = rule.onNodeWithContentDescription("App B").fetchSemanticsNode().boundsInRoot
        val aCenter = Offset(a.center.x - root.left, a.center.y - root.top)
        val bCenter = Offset(b.center.x - root.left, b.center.y - root.top)

        // Tap selects without launching.
        rule.onRoot().performTouchInput { click(aCenter) }
        rule.waitForIdle()
        assertEquals(setOf("pkg.a"), selected)
        rule.onRoot().performTouchInput { click(bCenter) }
        rule.waitForIdle()
        assertEquals(setOf("pkg.a", "pkg.b"), selected)
        // Tapping a selected app again deselects it.
        rule.onRoot().performTouchInput { click(aCenter) }
        rule.waitForIdle()
        assertEquals(setOf("pkg.b"), selected)
        assertTrue(!launched)
    }
}
