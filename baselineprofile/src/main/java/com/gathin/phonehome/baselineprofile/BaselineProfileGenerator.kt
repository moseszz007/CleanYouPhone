package com.gathin.phonehome.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Sample city for the weather-cities scenario (RU UI).
private const val SAMPLE_CITY = "Москва"

/**
 * Generates the baseline profile for CleanYouPhone: cold start, home page swipe,
 * adding a second page (collapsed widget, full-height grid), dashboard swipe,
 * the app drawer (including search), the launcher settings screen and the weather
 * cities dialog + cycling the city from the home widget.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
            // Open a neutral system app instead of pressHome(): when the launcher is the default
            // home, HOME would start it before startActivityAndWait and skew the startup profile.
            device.executeShellCommand("am start -a android.settings.SETTINGS")
            Thread.sleep(400)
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
            // Switch the app icon shape to circles and back (grid section near the top).
            val circleShape = device.findObject(By.text("Круглые")) ?: device.findObject(By.text("Circle"))
            runCatching { circleShape?.click() }
            Thread.sleep(400)
            val roundedShape = device.findObject(By.text("Скруглённые")) ?: device.findObject(By.text("Rounded"))
            runCatching { roundedShape?.click() }
            Thread.sleep(400)
            // Toggle the page indicator off and on in the home section.
            val pageIndicator = device.findObject(By.text("Индикатор страниц"))
                ?: device.findObject(By.text("Page indicator"))
            runCatching { pageIndicator?.click() }
            Thread.sleep(400)
            runCatching { pageIndicator?.click() }
            Thread.sleep(400)
            repeat(2) {
                device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 15)
                Thread.sleep(300)
            }

            // Weather cities: open the saved cities dialog, add a city, close it and cycle the
            // city by tapping the weather block on the home card.
            var citiesRow = device.findObject(By.textStartsWith("Города для погоды"))
            var scrolls = 0
            while (citiesRow == null && scrolls < 5) {
                device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 15)
                Thread.sleep(300)
                citiesRow = device.findObject(By.textStartsWith("Города для погоды"))
                scrolls++
            }
            runCatching { citiesRow?.click() }
            Thread.sleep(500)
            val cityInput = device.findObject(By.clazz("android.widget.EditText"))
            runCatching { cityInput?.setText(SAMPLE_CITY) }
            Thread.sleep(300)
            val addCity = device.findObject(By.text("Добавить")) ?: device.findObject(By.text("Add"))
            runCatching { addCity?.click() }
            Thread.sleep(400)
            val doneCities = device.findObject(By.text("Готово")) ?: device.findObject(By.text("Done"))
            runCatching { doneCities?.click() }
            Thread.sleep(400)
            device.pressBack()
            Thread.sleep(500)
            device.pressBack()
            Thread.sleep(600)
            val weatherX = (w * 0.80f).toInt()
            val weatherY = (h * 0.14f).toInt()
            device.click(weatherX, weatherY)
            Thread.sleep(900)
            device.click(weatherX, weatherY)
            Thread.sleep(900)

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
