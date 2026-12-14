package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppLanguage
import com.example.domain.tariff.DiscoCompany
import com.example.domain.tariff.NadraCnicRegionHelper
import com.example.domain.tariff.PakistanZoneOption
import com.example.ui.components.CnicVisualTransformation
import com.example.ui.components.QuickCnicResolveDialog
import com.example.ui.screens.OnboardingVoiceScreen
import com.example.ui.theme.BijliHisabTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `app name matches Play policy constraints and official brand`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Bijli Hisab", appName)
    assertTrue("Play Store title must be <= 30 chars", appName.length <= 30)
    assertFalse(appName.contains("2.0"))
  }

  @Test
  fun `CNIC visual transformation formats 13 digits and maps offsets safely`() {
    val vt = CnicVisualTransformation()
    val transformed = vt.filter(AnnotatedString("3630212345671"))
    assertEquals("36302-1234567-1", transformed.text.text)
    assertEquals(0, transformed.offsetMapping.originalToTransformed(0))
    assertEquals(5, transformed.offsetMapping.originalToTransformed(5))
    assertEquals(7, transformed.offsetMapping.originalToTransformed(6))
    assertEquals(15, transformed.offsetMapping.originalToTransformed(13))
    assertEquals(13, transformed.offsetMapping.transformedToOriginal(15))
  }

  @Test
  fun `onboarding CNIC input resolves MEPCO live and completes flow cleanly`() {
    var completedLang: AppLanguage? = null
    var completedZone: PakistanZoneOption? = null
    var completedCnic: String? = null

    composeTestRule.setContent {
      BijliHisabTheme(darkTheme = true) {
        OnboardingVoiceScreen(
          initialLanguage = AppLanguage.ENGLISH,
          initialDisco = DiscoCompany.LESCO,
          voiceIntroEnabled = false,
          onSelectLanguage = {},
          onCompleteOnboarding = { lang, zone, cnic ->
            completedLang = lang
            completedZone = zone
            completedCnic = cnic
          }
        )
      }
    }

    composeTestRule.onNodeWithTag("onboarding_list").performScrollToNode(hasTestTag("onboarding_cnic_input"))
    composeTestRule.onNodeWithTag("onboarding_cnic_input").performTextInput("3630212345671")
    composeTestRule.onNodeWithTag("onboarding_list").performScrollToNode(hasText("Multan / South Punjab", substring = true))
    composeTestRule.onNodeWithText("Multan / South Punjab", substring = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("onboarding_list").performScrollToNode(hasTestTag("onboarding_continue_button"))
    composeTestRule.onNodeWithTag("onboarding_continue_button").assertTextContains("MEPCO", substring = true)
    composeTestRule.onNodeWithTag("onboarding_continue_button").performClick()

    assertEquals(AppLanguage.ENGLISH, completedLang)
    assertEquals(DiscoCompany.MEPCO, completedZone?.disco)
    assertEquals("3630212345671", completedCnic)
  }

  @Test
  fun `quick CNIC resolve dialog verifies CNIC, switches DISCO, and opens Bill Lookup`() {
    var verifiedRaw: String? = null
    var lookupOpened = false

    composeTestRule.setContent {
      BijliHisabTheme(darkTheme = true) {
        QuickCnicResolveDialog(
          isUrdu = false,
          onDismiss = {},
          onVerifyAndSwitch = { raw ->
            verifiedRaw = raw
            NadraCnicRegionHelper.resolveCnic(raw)
          },
          onProceedToBillLookup = {
            lookupOpened = true
          }
        )
      }
    }

    composeTestRule.onNodeWithTag("quick_cnic_input").performTextInput("3520212345671")
    composeTestRule.onNodeWithTag("quick_cnic_verify_button").performClick()

    assertEquals("3520212345671", verifiedRaw)
    composeTestRule.onNodeWithText("35202-*******-1").assertIsDisplayed()
    composeTestRule.onNodeWithText("Workspace Active: LESCO", substring = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("quick_cnic_open_lookup_button").performClick()
    assertTrue(lookupOpened)
  }
}
