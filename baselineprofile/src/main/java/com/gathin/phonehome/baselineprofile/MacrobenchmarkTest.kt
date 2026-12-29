package com.gathin.phonehome.baselineprofile

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Macrobenchmarks for CleanYouPhone: cold startup time and home/drawer frame timing.
 * Run on a connected device with animations disabled:
 *   .\gradlew.bat :baselineprofile:connectedBenchmarkReleaseAndroidTest `
 *     "-Pandroid.testInstrumentationRunnerArguments.class=com.gathin.phonehome.baselineprofile.MacrobenchmarkTest"
 */
@RunWith(AndroidJUnit4::class)
class MacrobenchmarkTest {
    @get:Rule
    val rule = MacrobenchmarkRule()

    /**
     * Brings a neutral system app to the foreground before the launcher is started.
     * Used instead of pressHome(): when CleanYouPhone is the default home, HOME would start
     * the launcher itself and break cold-start / setup semantics.
     */
    private fun MacrobenchmarkScope.openSettingsApp() {
        device.executeShellCommand("am start -a android.settings.SETTINGS")
        Thread.sleep(400)
    }

    @Test
    fun startupCold() {
        rule.measureRepeated(
            packageName = PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = CompilationMode.DEFAULT,
            startupMode = StartupMode.COLD,
            iterations = 5,
            setupBlock = { openSettingsApp() }
        ) {
            startActivityAndWait()
        }
    }

    @Test
    fun homeUiFrames() {
        rule.measureRepeated(
            packageName = PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.DEFAULT,
            startupMode = StartupMode.WARM,
            iterations = 3,
            setupBlock = {
                openSettingsApp()
                startActivityAndWait()
                device.wait(Until.hasObject(By.pkg(PACKAGE).depth(0)), 5_000)
                Thread.sleep(800)
            }
        ) {
            val w = device.displayWidth
            val h = device.displayHeight
            // Swipe to the next page and back.
            device.swipe(w * 3 / 4, h / 2, w / 4, h / 2, 20)
            device.swipe(w / 4, h / 2, w * 3 / 4, h / 2, 20)
            // Open the app drawer, then close it.
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 20)
            Thread.sleep(400)
            device.pressBack()
            Thread.sleep(300)
        }
    }

    @Test
    fun dashboardFrames() {
        rule.measureRepeated(
            packageName = PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.DEFAULT,
            startupMode = StartupMode.WARM,
            iterations = 3,
            setupBlock = {
                openSettingsApp()
                startActivityAndWait()
                device.wait(Until.hasObject(By.pkg(PACKAGE).depth(0)), 5_000)
                Thread.sleep(800)
            }
        ) {
            val w = device.displayWidth
            val h = device.displayHeight
            // Open the dashboard from the left edge and swipe back to the home screen.
            device.swipe(5, h / 2, w * 3 / 4, h / 2, 20)
            Thread.sleep(300)
            device.swipe(w * 3 / 4, h / 2, 5, h / 2, 20)
            Thread.sleep(300)
        }
    }

    @Test
    fun drawerScrollFrames() {
        rule.measureRepeated(
            packageName = PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.DEFAULT,
            startupMode = StartupMode.WARM,
            iterations = 3,
            setupBlock = {
                openSettingsApp()
                startActivityAndWait()
                device.wait(Until.hasObject(By.pkg(PACKAGE).depth(0)), 5_000)
                Thread.sleep(800)
            }
        ) {
            val w = device.displayWidth
            val h = device.displayHeight
            // Open the app drawer and scroll the list twice.
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 20)
            Thread.sleep(500)
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 12)
            Thread.sleep(350)
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 12)
            Thread.sleep(350)
            device.pressBack()
            Thread.sleep(200)
        }
    }

    @Test
    fun settingsFrames() {
        rule.measureRepeated(
            packageName = PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.DEFAULT,
            startupMode = StartupMode.WARM,
            iterations = 3,
            setupBlock = {
                openSettingsApp()
                startActivityAndWait()
                device.wait(Until.hasObject(By.pkg(PACKAGE).depth(0)), 5_000)
                Thread.sleep(800)
            }
        ) {
            val w = device.displayWidth
            val h = device.displayHeight
            // Open the app drawer, type a launcher-settings query and open the settings screen.
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 20)
            Thread.sleep(500)
            val search = device.findObject(By.clazz("android.widget.EditText"))
            runCatching { search?.setText("settings") }
            Thread.sleep(500)
            val row = device.findObject(By.text("Настройки лаунчера"))
                ?: device.findObject(By.text("Launcher settings"))
            row?.click()
            Thread.sleep(900)
            // Scroll the settings list a bit and go back to the home screen.
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 15)
            Thread.sleep(300)
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 15)
            Thread.sleep(300)
            device.pressBack()
            Thread.sleep(300)
        }
    }

    @Test
    fun returnHomeFrames() {
        rule.measureRepeated(
            packageName = PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.DEFAULT,
            startupMode = StartupMode.WARM,
            iterations = 3,
            setupBlock = {
                openSettingsApp()
                startActivityAndWait()
                device.wait(Until.hasObject(By.pkg(PACKAGE).depth(0)), 5_000)
                Thread.sleep(800)
            }
        ) {
            // Leave to another app and bring the launcher task back: measures the screen
            // re-appearing after the activity is resumed from the background. Note: a plain
            // HOME press when the launcher is the default home resumes it without any redraw
            // (zero frames), which FrameTimingMetric cannot record, hence the explicit start.
            device.executeShellCommand("am start -a android.settings.SETTINGS")
            Thread.sleep(900)
            device.executeShellCommand("am start -n $PACKAGE/.MainActivity")
            Thread.sleep(900)
        }
    }

    private companion object {
        const val PACKAGE = "com.gathin.phonehome"
    }
}
