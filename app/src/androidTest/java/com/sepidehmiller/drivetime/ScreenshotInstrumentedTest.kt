package com.sepidehmiller.drivetime

import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.activeWindow
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.uiAutomator
import androidx.test.uiautomator.waitForStable
import org.junit.BeforeClass
import org.junit.ClassRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4
import tools.fastlane.screengrab.Screengrab
import tools.fastlane.screengrab.UiAutomatorScreenshotStrategy
import tools.fastlane.screengrab.locale.LocaleTestRule


@RunWith(JUnit4::class)
class ScreenshotInstrumentedTest {
    @Rule
    @JvmField
    var activityRule: ActivityScenarioRule<MainActivity?> = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun testTakeScreenshot() {
        uiAutomator {
            device.activeWindow().waitForStable()
            Screengrab.screenshot("main_screen_empty")
            val out = java.io.ByteArrayOutputStream()
            device.dumpWindowHierarchy(out)
            android.util.Log.d("UIDUMP", out.toString())
            val goButton = device.findObject(By.res("go_button"))
            goButton.click()

            device.activeWindow().waitForStable()
            Screengrab.screenshot("input_screen")

            val dayHours = device.findObject(
                By.res("day_hours"))
            dayHours.click()
            type("1")

            val dayMinutes = device.findObject(
                By.res("day_minutes")
            )
            dayMinutes.click()
            type("30")

            onElement { textAsString() == "Log Drive Time"}.click()
            device.activeWindow().waitForStable()
            Screengrab.screenshot("main_screen_with_day")
        }
    }

    companion object {
        @ClassRule
        @JvmField
        val localeTestRule: LocaleTestRule = LocaleTestRule()

        @BeforeClass
        @JvmStatic
        fun setUpScreenshotStrategy() {
            Screengrab.setDefaultScreenshotStrategy(UiAutomatorScreenshotStrategy())
        }
    }
}
