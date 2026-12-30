package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupSmokeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchesSplashTransitionsToLoginAndPastesM3uUrl() {
        val sampleUrl = "http://panel.example.com:8080/get.php?username=demo&password=secret&type=m3u_plus"
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = appContext.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("m3u", "  $sampleUrl\n"))
        assertNotNull("Clipboard primaryClip should be set", clipboard.primaryClip)

        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(3_000L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tab_m3u").performClick()
        composeTestRule.waitForIdle()

        val btnBounds = composeTestRule.onNodeWithTag("btn_paste_m3u_link").fetchSemanticsNode().boundsInRoot
        val fieldBounds = composeTestRule.onNodeWithTag("input_m3u_url").fetchSemanticsNode().boundsInRoot
        println("BTN_BOUNDS=$btnBounds FIELD_BOUNDS=$fieldBounds")

        composeTestRule.onNodeWithTag("btn_paste_field").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val lastToast = org.robolectric.shadows.ShadowToast.getTextOfLatestToast()
        println("LAST_TOAST_AFTER_FIELD_PASTE=$lastToast")
        composeTestRule.onNodeWithTag("input_m3u_url").assertTextContains(sampleUrl)
    }
}
