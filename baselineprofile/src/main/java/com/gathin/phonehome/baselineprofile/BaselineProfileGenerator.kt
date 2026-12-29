package com.gathin.phonehome.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the baseline profile for CleanYouPhone: cold start, home page swipe,
 * adding a second page (collapsed widget, full-height grid), dashboard swipe,
 * the app drawer (including search) and the launcher settings screen.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.pkg(PACKAGE).depth(0)), 5_000)
            val w = device.displayWidth
            val h = device.displayHeight
            // Let the home grid, widgets and weather settle.
            Thread.sleep(1_200)

            // Swipe to the next page and back.
            device.swipe(w * 3 / 4, h / 2, w / 4, h / 2, 20)
            Thread.sleep(700)
            device.swipe(w / 4, h / 2, w * 3 / 4, h / 2, 20)
            Thread.sleep(700)

            // Add a second page from the empty-space menu: the widget block collapses and the
            // grid uses the full height there, then swipe back to the first page.
            val emptyX = w / 2
            val emptyY = (h * 0.78f).toInt()
            device.swipe(emptyX, emptyY, emptyX, emptyY, 200)
            Thread.sleep(500)
            val addPage = device.findObject(By.text("Добавить страницу"))
                ?: device.findObject(By.text("Add page"))
            addPage?.click()
            Thread.sleep(700)
            device.swipe(w / 4, h / 2, w * 3 / 4, h / 2, 20)
            Thread.sleep(700)

            // Open the dashboard (swipe from the left edge) and close it.
            device.swipe(5, h / 2, w * 3 / 4, h / 2, 20)
            Thread.sleep(700)
            device.swipe(w * 3 / 4, h / 2, 5, h / 2, 20)
            Thread.sleep(700)

            // Open the app drawer.
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 20)
            Thread.sleep(1_000)

            // Search in the drawer and open the launcher settings screen, scroll it and go back.
            val search = device.findObject(By.clazz("android.widget.EditText"))
            runCatching { search?.setText("settings") }
            Thread.sleep(500)
            val settingsRow = device.findObject(By.text("Настройки лаунчера"))
                ?: device.findObject(By.text("Launcher settings"))
            settingsRow?.click()
            Thread.sleep(900)
            repeat(2) {
                device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 15)
                Thread.sleep(300)
            }
            device.pressBack()
            Thread.sleep(600)

            // Open and close settings from the drawer.
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 20)
            Thread.sleep(800)
            device.findObject(By.text("Настройки"))?.click()
            Thread.sleep(1_000)
            device.pressBack()
            Thread.sleep(500)
        }
    }

    private companion object {
        const val PACKAGE = "com.gathin.phonehome"
    }
}
