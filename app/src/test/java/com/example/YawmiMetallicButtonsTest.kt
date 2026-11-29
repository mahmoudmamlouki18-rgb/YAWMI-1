package com.example

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.i18n.ProvideYawmiLocale
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.ui.components.YawmiMetallicButton
import com.example.ui.components.YawmiMetallicButtonTokens
import com.example.ui.components.YawmiMetallicFab
import com.example.ui.components.YawmiMetallicOutlinedButton
import com.example.ui.components.wcagContrastRatio
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.YawmiDarkMetallicPalette
import com.example.ui.theme.YawmiLightMetallicPalette
import com.example.ui.theme.YawmiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YawmiMetallicButtonsTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun metallicButton_rendersCompositeContent_handlesClicksDisabledAndMinTouchTarget() {
    var enabledClicks = 0
    var disabledClicks = 0
    var capturedEnabledColor = Color.Unspecified
    var capturedDisabledColor = Color.Unspecified
    var capturedDisabledBg = Color.Unspecified

    composeTestRule.setContent {
      YawmiTheme(themeMode = AppThemeMode.DARK) {
        capturedDisabledBg = MaterialTheme.colorScheme.surfaceContainerHigh
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          YawmiMetallicButton(
            onClick = { enabledClicks++ },
            modifier = Modifier.testTag("metallic_btn_enabled"),
          ) {
            capturedEnabledColor = LocalContentColor.current
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = "Save icon",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Task")
          }

          YawmiMetallicButton(
            onClick = { disabledClicks++ },
            enabled = false,
            modifier = Modifier.testTag("metallic_btn_disabled"),
          ) {
            capturedDisabledColor = LocalContentColor.current
            Text("Disabled")
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    val enabledNode = composeTestRule.onNodeWithTag("metallic_btn_enabled")
    enabledNode.assertIsDisplayed()
    enabledNode.assertIsEnabled()
    enabledNode.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    enabledNode.assertHeightIsAtLeast(48.dp)
    enabledNode.assertWidthIsAtLeast(48.dp)
    composeTestRule.onNodeWithText("Save Task").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Save icon").assertIsDisplayed()

    enabledNode.performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, enabledClicks)

    val disabledNode = composeTestRule.onNodeWithTag("metallic_btn_disabled")
    disabledNode.assertIsDisplayed()
    disabledNode.assertIsNotEnabled()
    disabledNode.assertHeightIsAtLeast(48.dp)
    disabledNode.performClick()
    composeTestRule.waitForIdle()
    assertEquals(0, disabledClicks)

    // Verify ink contrast against every foil stop (normal & pressed)
    YawmiDarkMetallicPalette.foilStops.forEachIndexed { idx, stop ->
      val ratio = wcagContrastRatio(capturedEnabledColor, stop)
      assertTrue("Button foil stop[$idx] contrast ${"%.2f".format(ratio)}:1 < 4.5:1", ratio >= 4.5)
    }
    YawmiMetallicButtonTokens.PressedFoilStops.forEachIndexed { idx, stop ->
      val ratio = wcagContrastRatio(capturedEnabledColor, stop)
      assertTrue("Pressed foil stop[$idx] contrast ${"%.2f".format(ratio)}:1 < 4.5:1", ratio >= 4.5)
    }
    assertTrue(wcagContrastRatio(capturedDisabledColor, capturedDisabledBg) >= 4.5)
  }

  @Test
  fun metallicButton_supportsDarkLightAndMirrorsRtlLtr() {
    var darkLtrClicks = 0
    var lightRtlClicks = 0
    lateinit var darkLtrBrush: Brush
    lateinit var lightRtlBrush: Brush
    lateinit var ltrDir: LayoutDirection
    lateinit var rtlDir: LayoutDirection

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            ltrDir = LocalLayoutDirection.current
            darkLtrBrush = LocalYawmiMetallicPalette.current.foilBrush(ltrDir)
            YawmiMetallicButton(
              onClick = { darkLtrClicks++ },
              modifier = Modifier.testTag("btn_dark_ltr"),
            ) {
              Text("Continue")
            }
          }
        }
        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            rtlDir = LocalLayoutDirection.current
            lightRtlBrush = LocalYawmiMetallicPalette.current.foilBrush(rtlDir)
            YawmiMetallicButton(
              onClick = { lightRtlClicks++ },
              modifier = Modifier.testTag("btn_light_rtl"),
            ) {
              Text("متابعة")
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    assertEquals(LayoutDirection.Ltr, ltrDir)
    assertEquals(LayoutDirection.Rtl, rtlDir)
    assertNotEquals(darkLtrBrush, lightRtlBrush)

    composeTestRule.onNodeWithTag("btn_dark_ltr").performClick()
    composeTestRule.onNodeWithTag("btn_light_rtl").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, darkLtrClicks)
    assertEquals(1, lightRtlClicks)
  }

  @Test
  fun metallicOutlinedButton_verifiesRimBorderCalmSurfacePressedDisabledAndContrast() {
    var clickCount = 0
    var disabledClicks = 0
    var wasPressedObserved = false
    var isPressedState = false

    var darkSurface = Color.Unspecified
    var darkText = Color.Unspecified
    var lightSurface = Color.Unspecified
    var lightText = Color.Unspecified
    var lightDisabledBg = Color.Unspecified
    var lightDisabledText = Color.Unspecified

    lateinit var ltrRim: Brush
    lateinit var rtlRim: Brush

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            isPressedState = pressed
            if (pressed) wasPressedObserved = true

            ltrRim = LocalYawmiMetallicPalette.current.rimBrush(LocalLayoutDirection.current)
            darkSurface = MaterialTheme.colorScheme.surface
            YawmiMetallicOutlinedButton(
              onClick = { clickCount++ },
              interactionSource = interaction,
              modifier = Modifier.testTag("outlined_dark_ltr"),
            ) {
              darkText = LocalContentColor.current
              Text("Cancel")
            }
          }
        }

        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            rtlRim = LocalYawmiMetallicPalette.current.rimBrush(LocalLayoutDirection.current)
            lightSurface = MaterialTheme.colorScheme.surface
            lightDisabledBg = MaterialTheme.colorScheme.surfaceContainerLow

            YawmiMetallicOutlinedButton(
              onClick = {},
              modifier = Modifier.testTag("outlined_light_rtl"),
            ) {
              lightText = LocalContentColor.current
              Text("إلغاء")
            }

            YawmiMetallicOutlinedButton(
              onClick = { disabledClicks++ },
              enabled = false,
              modifier = Modifier.testTag("outlined_light_disabled"),
            ) {
              lightDisabledText = LocalContentColor.current
              Text("معطل")
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    // Multi-stop metallic rim & LTR/RTL mirroring
    assertTrue(YawmiDarkMetallicPalette.rimStops.distinct().size >= 3)
    assertTrue(YawmiLightMetallicPalette.rimStops.distinct().size >= 3)
    assertNotEquals(ltrRim, rtlRim)

    val darkBtn = composeTestRule.onNodeWithTag("outlined_dark_ltr")
    darkBtn.assertIsDisplayed()
    darkBtn.assertIsEnabled()
    darkBtn.assertHeightIsAtLeast(48.dp)
    darkBtn.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))

    // Simulate press and release
    darkBtn.performTouchInput { down(center) }
    composeTestRule.waitForIdle()
    assertTrue("Pressed state should become true on touch down", isPressedState)
    darkBtn.performTouchInput { up() }
    composeTestRule.waitForIdle()
    assertTrue(wasPressedObserved)
    assertFalse(isPressedState)
    assertEquals(1, clickCount)

    // Disabled state
    val disabledBtn = composeTestRule.onNodeWithTag("outlined_light_disabled")
    disabledBtn.assertIsNotEnabled()
    disabledBtn.assertHeightIsAtLeast(48.dp)
    disabledBtn.performClick()
    composeTestRule.waitForIdle()
    assertEquals(0, disabledClicks)

    // Contrast checks on calm interior surface
    assertTrue(wcagContrastRatio(darkText, darkSurface) >= 4.5)
    assertTrue(wcagContrastRatio(lightText, lightSurface) >= 4.5)
    assertTrue(wcagContrastRatio(lightDisabledText, lightDisabledBg) >= 4.5)
  }

  @Test
  fun metallicFab_verifiesClickAccessibilityMinSizeContrastAndDarkLightRtlLtr() {
    var darkClicks = 0
    var lightClicks = 0
    var disabledClicks = 0
    var darkIconInk = Color.Unspecified
    var lightIconInk = Color.Unspecified
    var disabledIconInk = Color.Unspecified
    var disabledFabBg = Color.Unspecified

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            YawmiMetallicFab(
              onClick = { darkClicks++ },
              contentDescription = "Add task dark",
              modifier = Modifier.testTag("fab_dark_ltr"),
            ) {
              darkIconInk = LocalContentColor.current
              Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
            }
          }
        }

        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            disabledFabBg = MaterialTheme.colorScheme.surfaceContainerHigh
            YawmiMetallicFab(
              onClick = { lightClicks++ },
              contentDescription = "إضافة مهمة",
              modifier = Modifier.testTag("fab_light_rtl"),
            ) {
              lightIconInk = LocalContentColor.current
              Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
            }

            YawmiMetallicFab(
              onClick = { disabledClicks++ },
              enabled = false,
              contentDescription = "معطل",
              modifier = Modifier.testTag("fab_disabled"),
            ) {
              disabledIconInk = LocalContentColor.current
              Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    val darkFab = composeTestRule.onNodeWithTag("fab_dark_ltr")
    darkFab.assertIsDisplayed()
    darkFab.assertIsEnabled()
    darkFab.assertHeightIsAtLeast(48.dp)
    darkFab.assertWidthIsAtLeast(48.dp)
    darkFab.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    composeTestRule.onNodeWithContentDescription("Add task dark").assertIsDisplayed()
    darkFab.performClick()

    val lightFab = composeTestRule.onNodeWithTag("fab_light_rtl")
    lightFab.assertIsDisplayed()
    lightFab.assertIsEnabled()
    lightFab.assertHeightIsAtLeast(48.dp)
    lightFab.assertWidthIsAtLeast(48.dp)
    composeTestRule.onNodeWithContentDescription("إضافة مهمة").assertIsDisplayed()
    lightFab.performClick()

    val disabledFab = composeTestRule.onNodeWithTag("fab_disabled")
    disabledFab.assertIsNotEnabled()
    disabledFab.assertHeightIsAtLeast(48.dp)
    disabledFab.performClick()

    composeTestRule.waitForIdle()
    assertEquals(1, darkClicks)
    assertEquals(1, lightClicks)
    assertEquals(0, disabledClicks)

    YawmiDarkMetallicPalette.foilStops.forEachIndexed { idx, stop ->
      assertTrue("Dark FAB stop[$idx] contrast < 4.5:1", wcagContrastRatio(darkIconInk, stop) >= 4.5)
    }
    YawmiLightMetallicPalette.foilStops.forEachIndexed { idx, stop ->
      assertTrue("Light FAB stop[$idx] contrast < 4.5:1", wcagContrastRatio(lightIconInk, stop) >= 4.5)
    }
    assertTrue(wcagContrastRatio(disabledIconInk, disabledFabBg) >= 4.5)
  }
}
