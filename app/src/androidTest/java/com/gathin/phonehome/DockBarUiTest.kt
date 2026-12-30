package com.gathin.phonehome

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gathin.phonehome.data.AppInfo
import com.gathin.phonehome.ui.components.DockBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DockBarUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val apps = listOf(
        AppInfo("pkg.a", ".A", "App A", false),
        AppInfo("pkg.b", ".B", "App B", false),
        AppInfo("pkg.c", ".C", "App C", false)
    )

    @Test
    fun dockEditModeDragReordersAndTapDoesNotLaunch() {
        var launched: String? = null
        var reordered: Pair<String, Int>? = null
        rule.setContent {
            DockBar(
                apps = apps,
                onLaunch = { launched = it.label },
                onLongPress = { _, _ -> },
                modifier = Modifier.fillMaxWidth(),
                editMode = true,
                onReorder = { app, index -> reordered = app.label to index }
            )
        }
        rule.waitForIdle()

        // In edit mode a plain tap on a dock icon must not launch the app.
        rule.onNodeWithContentDescription("App A").performClick()
        rule.waitForIdle()
        assertNull(launched)

        // Long press and drag the first dock icon onto the last one: the dock reorders.
        val a = rule.onNodeWithContentDescription("App A").fetchSemanticsNode().boundsInRoot
        val c = rule.onNodeWithContentDescription("App C").fetchSemanticsNode().boundsInRoot
        rule.onRoot().performTouchInput {
            down(a.center)
            advanceEventTime(500)
            val steps = 12
            repeat(steps) { step ->
                val t = (step + 1) / steps.toFloat()
                moveTo(Offset(a.center.x + (c.center.x - a.center.x) * t, a.center.y))
                advanceEventTime(20)
            }
            up()
        }
        rule.waitForIdle()
        assertEquals("App A" to 2, reordered)
    }

    @Test
    fun dockNormalTapLaunchesApp() {
        var launched: String? = null
        rule.setContent {
            DockBar(
                apps = apps,
                onLaunch = { launched = it.label },
                onLongPress = { _, _ -> },
                modifier = Modifier.fillMaxWidth()
            )
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("App B").performClick()
        rule.waitForIdle()
        assertEquals("App B", launched)
    }
}
