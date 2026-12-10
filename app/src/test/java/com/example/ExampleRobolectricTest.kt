package com.example

import android.content.Context
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.VeilVpnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Veil VPN", appName)
  }

  @Test
  fun `home screen displays shield controls and navigates to settings`() {
    composeTestRule.setContent {
      VeilVpnTheme { VeilVpnApp(widthSizeClass = WindowWidthSizeClass.Compact) }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("power_toggle_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("region_selector_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("region_selector_card").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("region_row_uk-lon").assertIsDisplayed()
    composeTestRule.onNodeWithTag("region_row_uk-lon").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Auto-connect on startup").assertIsDisplayed()
    composeTestRule.onNodeWithTag("auto_connect_switch").assertIsDisplayed()
  }
}
