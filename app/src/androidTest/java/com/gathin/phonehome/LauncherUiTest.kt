package com.gathin.phonehome

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gathin.phonehome.data.model.HomeMode
import com.gathin.phonehome.data.model.LauncherSettings
import com.gathin.phonehome.data.model.ThemeMode
import com.gathin.phonehome.data.model.UpdateUiState
import com.gathin.phonehome.data.weather.WeatherData
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import com.gathin.phonehome.ui.components.ActionMenuGrid
import com.gathin.phonehome.ui.components.MenuAction
import com.gathin.phonehome.ui.components.ClockWeatherCard
import com.gathin.phonehome.ui.components.IosClockTile
import com.gathin.phonehome.ui.components.IosWeatherTile
import com.gathin.phonehome.ui.components.PinDialog
import com.gathin.phonehome.ui.onboarding.OnboardingScreen
import com.gathin.phonehome.ui.settings.LauncherSettingsScreen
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

    @androidx.compose.runtime.Composable
    private fun SettingsContent(
        settings: LauncherSettings = LauncherSettings(),
        updateState: UpdateUiState = UpdateUiState.Idle,
        onCheckUpdates: () -> Unit = {},
        onTheme: (ThemeMode) -> Unit = {},
        onWeatherCities: (String, List<String>) -> Unit = { _, _ -> },
        onIconShape: (String) -> Unit = {},
        onRestoreAutoBackup: () -> Boolean = { false },
        onPageIndicator: (Boolean) -> Unit = {},
        onAutoCheckUpdates: () -> Unit = {}
    ) {
        LauncherSettingsScreen(
            settings = settings,
            apps = emptyList(),
            onBack = {},
            onTheme = onTheme,
            onColumns = {},
            onRows = {},
            onHomeMode = {},
            onHomePages = {},
            onPageIndicator = onPageIndicator,
            onEffects = {},
            onLightMode = {},
            onIconSize = {},
            onIconShape = onIconShape,
            onLabelSize = {},
            onNotificationDots = {},
            onSwipeUp = {},
            onSwipeDown = {},
            onDoubleTapLock = {},
            onLockDesktop = {},
            onHomeWidgets = {},
            onDock = {},
            onClearFavorites = {},
            onSeasonal = {},
            onSeason = {},
            onGlass = {},
            onDrawerBlur = {},
            onWeather = {},
            onWeatherCity = {},
            onWeatherCities = onWeatherCities,
            onHideLabels = {},
            onTwoLineLabels = {},
            onAutoLabelColor = {},
            onToggleHidden = {},
            onSetAppLockPin = {},
            onClearAppLock = {},
            onToggleLocked = {},
            onExport = { "{}" },
            onRestore = { false },
            onRestoreAutoBackup = onRestoreAutoBackup,
            onOpenWallpapers = {},
            onClearWallpaper = {},
            onOpenSeniorSettings = {},
            updateState = updateState,
            onCheckUpdates = onCheckUpdates,
            onAutoCheckUpdates = onAutoCheckUpdates
        )
    }

    @Test
    fun settingsAutoChecksUpdatesWhenVisible() {
        var autoChecks = 0
        rule.setContent { SettingsContent(onAutoCheckUpdates = { autoChecks++ }) }
        rule.waitForIdle()
        assertEquals(1, autoChecks)
    }

    private fun scrollToText(text: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    }

    private fun openCategory(title: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(title))
        rule.onNodeWithText(title).performClick()
        rule.waitForIdle()
    }

    @Test
    fun settingsPageIndicatorToggleInvokesCallback() {
        var value: Boolean? = null
        rule.setContent { SettingsContent(onPageIndicator = { value = it }) }
        openCategory("Главный экран")
        scrollToText("Индикатор страниц")
        rule.onNodeWithText("Индикатор страниц").performClick()
        assertEquals(false, value)
    }

    @Test
    fun settingsAutoBackupButtonRestores() {
        var calls = 0
        rule.setContent { SettingsContent(onRestoreAutoBackup = { calls++; true }) }
        openCategory("Система")
        scrollToText("Авто-копия")
        rule.onNodeWithText("Авто-копия").performClick()
        assertEquals(1, calls)
        scrollToText("Настройки восстановлены")
        rule.onNodeWithText("Настройки восстановлены").assertIsDisplayed()
    }

    @Test
    fun settingsIconShapeSelectionInvokesCallback() {
        var chosen: String? = null
        rule.setContent { SettingsContent(onIconShape = { chosen = it }) }
        openCategory("Главный экран")
        scrollToText("Круглые")
        rule.onNodeWithText("Круглые").performClick()
        assertEquals("circle", chosen)
        scrollToText("Квадратные")
        rule.onNodeWithText("Квадратные").performClick()
        assertEquals("square", chosen)
    }

    @Test
    fun settingsThemeSelectionInvokesCallback() {
        var chosen: ThemeMode? = null
        rule.setContent { SettingsContent(onTheme = { chosen = it }) }
        openCategory("Оформление")
        scrollToText("Светлая")
        rule.onNodeWithText("Светлая").performClick()
        assertEquals(ThemeMode.LIGHT, chosen)
    }

    @Test
    fun settingsUpdatesSectionShowsAllStates() {
        var checks = 0
        var state by mutableStateOf<UpdateUiState>(UpdateUiState.Idle)
        rule.setContent {
            SettingsContent(updateState = state, onCheckUpdates = { checks++ })
        }
        openCategory("Система")
        scrollToText("Проверить обновления")
        rule.onNodeWithText("Проверить обновления").assertIsDisplayed().performClick()
        assertEquals(1, checks)
        state = UpdateUiState.Checking
        rule.waitForIdle()
        scrollToText("Проверка обновлений…")
        rule.onNodeWithText("Проверка обновлений…").assertIsDisplayed()
        state = UpdateUiState.UpToDate("1.2.39")
        rule.waitForIdle()
        scrollToText("Установлена последняя версия")
        rule.onNodeWithText("Установлена последняя версия").assertIsDisplayed()
        state = UpdateUiState.Available("1.2.39", "1.2.40", "https://example.com/release")
        rule.waitForIdle()
        scrollToText("Доступно обновление 1.2.40")
        rule.onNodeWithText("Доступно обновление 1.2.40").assertIsDisplayed()
        rule.onNodeWithText("Открыть на GitHub").assertExists()
        state = UpdateUiState.Error
        rule.waitForIdle()
        scrollToText("Не удалось проверить обновления")
        rule.onNodeWithText("Не удалось проверить обновления").assertIsDisplayed()
        rule.onNodeWithText("Проверить обновления").performClick()
        assertEquals(2, checks)
    }

    @Test
    fun clockWidgetCardShowsWeatherAndFeelsLike() {
        rule.setContent {
            ClockWeatherCard(
                weather = WeatherData(
                    city = "Пенза",
                    temperature = -5,
                    code = 3,
                    day = true,
                    min = -10,
                    max = -5,
                    feelsLike = -9
                ),
                active = false
            )
        }
        rule.onNodeWithText("Пенза").assertIsDisplayed()
        rule.onNodeWithText("-5°").assertIsDisplayed()
        rule.onNodeWithText("Ощущ. -9°").assertIsDisplayed()
    }

    @Test
    fun analogClockTileHasAccessibilityDescription() {
        rule.setContent { IosClockTile(active = false) }
        rule.onNodeWithContentDescription("Часы:", substring = true).assertExists()
    }

    @Test
    fun weatherTileClicksAndCyclesCity() {
        var clicks = 0
        rule.setContent {
            IosWeatherTile(
                weather = WeatherData(
                    city = "Пенза",
                    temperature = -5,
                    code = 3,
                    day = true,
                    min = -10,
                    max = -5,
                    feelsLike = -9
                ),
                onWeatherClick = { clicks++ }
            )
        }
        rule.onNodeWithText("Пенза").assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun weatherCitiesDialogAddsCity() {
        var saved: Pair<String, List<String>>? = null
        rule.setContent {
            SettingsContent(onWeatherCities = { active, cities -> saved = active to cities })
        }
        openCategory("Виджеты и погода")
        scrollToText("Города для погоды: 1")
        rule.onNodeWithText("Города для погоды: 1").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("Москва")
        rule.onNodeWithText("Добавить").performClick()
        assertEquals("Москва", saved?.first)
        assertEquals(listOf("Пенза", "Москва"), saved?.second)
    }

    @Test
    fun settingsHubOpensCategoryWithItsOwnSections() {
        rule.setContent { SettingsContent() }
        openCategory("Виджеты и погода")
        rule.onNodeWithText("Погода (сейчас)").assertExists()
        rule.onNodeWithText("Тёмная").assertDoesNotExist()
    }

    @Test
    fun actionMenuGridRendersCompactTilesAndClicks() {
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                ActionMenuGrid(
                    actions = listOf(
                        MenuAction(Icons.Outlined.Info, "Инфо", { clicks++ }),
                        MenuAction(Icons.Outlined.Delete, "Удалить", { clicks += 10 }, danger = true)
                    )
                )
            }
        }
        rule.onNodeWithText("Инфо").assertIsDisplayed().performClick()
        assertEquals(1, clicks)
        rule.onNodeWithText("Удалить").assertIsDisplayed().performClick()
        assertEquals(11, clicks)
    }

}
