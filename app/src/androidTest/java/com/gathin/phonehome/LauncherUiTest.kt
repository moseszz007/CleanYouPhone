package com.gathin.phonehome

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.ui.components.PinDialog
import com.gathin.phonehome.ui.onboarding.OnboardingScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun pinDialogValidatesAndConfirms() {
        var confirmed: String? = null
        rule.setContent {
            PinDialog(
                title = "PIN",
                confirmLabel = "OK",
                onDismiss = {},
                onConfirm = { confirmed = it }
            )
        }
        rule.onNodeWithText("PIN").assertIsDisplayed()
        rule.onNodeWithText("OK").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextInput("12a")
        rule.onNodeWithText("OK").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextClearance()
        rule.onNode(hasSetTextAction()).performTextInput("1234")
        rule.onNodeWithText("OK").assertIsEnabled().performClick()
        assertEquals("1234", confirmed)
    }

    @Test
    fun onboardingChangesModeAndFinishes() {
        var finished = false
        var selectedMode: HomeMode? = null
        rule.setContent {
            OnboardingScreen(
                settings = LauncherSettings(),
                onMode = { selectedMode = it },
                onOpenWallpapers = {},
                onFinish = { finished = true }
            )
        }
        rule.onNodeWithText("Настройка CleanYouPhone").assertIsDisplayed()
        rule.onNodeWithText("Все приложения на экранах").performClick()
        assertEquals(HomeMode.ALL_APPS, selectedMode)
        rule.onNodeWithText("Начать").performScrollTo().performClick()
        assertTrue(finished)
    }

    @Test
    fun rtlLayoutKeepsOnboardingUsable() {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                OnboardingScreen(
                    settings = LauncherSettings(),
                    onMode = {},
                    onOpenWallpapers = {},
                    onFinish = {}
                )
            }
        }
        rule.onNodeWithText("Настройка CleanYouPhone").assertIsDisplayed()
        rule.onNodeWithText("Начать").assertExists()
    }
}
