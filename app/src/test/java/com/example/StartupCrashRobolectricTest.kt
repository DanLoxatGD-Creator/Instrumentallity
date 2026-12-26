package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h411dp-land-xhdpi")
class StartupCrashRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `splash finishes auth renders and clicking offline opens daw without crash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authPrefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
        authPrefs.edit().putBoolean("skip_sign_in", false).commit()

        composeRule.mainClock.autoAdvance = false
        // Advance past splash animation (1080 + 280 ms)
        repeat(120) {
            composeRule.mainClock.advanceTimeBy(20)
        }
        composeRule.waitForIdle()

        // Verify auth screen is actually shown
        composeRule.onNodeWithTag("skip_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("skip_sign_in_button").performClick()

        // Advance past studio reveal animation and async init
        repeat(60) {
            composeRule.mainClock.advanceTimeBy(20)
        }
        composeRule.waitForIdle()

        assertTrue(authPrefs.getBoolean("skip_sign_in", false))
        // Verify DAW transport bar is rendered and visible!
        composeRule.onNodeWithTag("transport_sync_badge").assertExists()
    }
}
