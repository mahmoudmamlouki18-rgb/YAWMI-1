package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.di.DefaultAppContainer
import com.example.core.i18n.ProvideYawmiLocale
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.core.time.GreetingPeriod
import com.example.core.time.LocalClock
import com.example.data.local.db.YawmiDatabase
import com.example.domain.category.CategoryUseCases
import com.example.feature.tasks.components.CategoryManagerSheet
import com.example.feature.tasks.components.CategoryTokens
import com.example.ui.components.accessibleInkOn
import com.example.ui.components.metallicRimBorder
import com.example.ui.components.metallicSheenBackground
import com.example.ui.components.wcagContrastRatio
import com.example.ui.components.wcagRelativeLuminance
import com.example.ui.theme.GOLD_ANTIQUE
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.GOLD_INK
import com.example.ui.theme.LIGHT_GOLD_TEXT
import com.example.ui.theme.YawmiTheme
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class ModifiersTestClock : LocalClock {
  override fun currentDate(): LocalDate = LocalDate.of(2026, 11, 28)

  override fun currentTime(): LocalTime = LocalTime.of(10, 0)

  override fun currentEpochMs(): Long = 1_764_324_000_000L

  override fun greetingPeriod(): GreetingPeriod = GreetingPeriod.MORNING
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YawmiMetallicModifiersTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun wcagLuminanceAndContrastRatio_matchReferenceValues() {
    assertEquals(0.0, wcagRelativeLuminance(Color.Black), 1e-6)
    assertEquals(1.0, wcagRelativeLuminance(Color.White), 1e-6)
    assertEquals(21.0, wcagContrastRatio(Color.Black, Color.White), 1e-3)
    assertEquals(
      wcagContrastRatio(GOLD_INK, GOLD_BASE),
      wcagContrastRatio(GOLD_BASE, GOLD_INK),
      1e-6,
    )
    assertTrue(wcagContrastRatio(GOLD_INK, GOLD_BASE) >= 8.9)
  }

  @Test
  fun accessibleInkOn_selectsHighestContrastOnEdgeAndMidtoneColors() {
    assertEquals(GOLD_INK, accessibleInkOn(Color.White))
    assertEquals(Color.White, accessibleInkOn(Color.Black))
    assertEquals(Color.White, accessibleInkOn(GOLD_INK))

    // Bright & mid metallic gold tones -> dark ink
    assertEquals(GOLD_INK, accessibleInkOn(GOLD_CHAMPAGNE))
    assertEquals(GOLD_INK, accessibleInkOn(GOLD_BRIGHT))
    assertEquals(GOLD_INK, accessibleInkOn(GOLD_BASE))
    assertEquals(GOLD_INK, accessibleInkOn(GOLD_DEEP))

    // Deep light gold & antique gold -> white ink
    assertEquals(Color.White, accessibleInkOn(LIGHT_GOLD_TEXT))
    assertEquals(Color.White, accessibleInkOn(GOLD_ANTIQUE))

    // Neutral midtones around crossover
    val lightMidGray = Color(0xFF909090)
    val darkMidGray = Color(0xFF555555)
    assertEquals(GOLD_INK, accessibleInkOn(lightMidGray))
    assertEquals(Color.White, accessibleInkOn(darkMidGray))
    assertTrue(wcagContrastRatio(accessibleInkOn(lightMidGray), lightMidGray) >= 4.5)
    assertTrue(wcagContrastRatio(accessibleInkOn(darkMidGray), darkMidGray) >= 4.5)
  }

  @Test
  fun accessibleInkOn_achievesWcagAaAcrossAllCategoryTokensInDarkAndLightThemes() {
    val darkSwatches = mutableMapOf<String, Color>()
    val lightSwatches = mutableMapOf<String, Color>()

    composeTestRule.setContent {
      YawmiTheme(themeMode = AppThemeMode.DARK) {
        CategoryTokens.COLOR_TOKENS.forEach { token ->
          darkSwatches[token] = CategoryTokens.resolveColor(token)
        }
      }
      YawmiTheme(themeMode = AppThemeMode.LIGHT) {
        CategoryTokens.COLOR_TOKENS.forEach { token ->
          lightSwatches[token] = CategoryTokens.resolveColor(token)
        }
      }
    }
    composeTestRule.waitForIdle()

    assertEquals(5, darkSwatches.size)
    assertEquals(5, lightSwatches.size)

    darkSwatches.forEach { (token, swatch) ->
      val ink = accessibleInkOn(swatch)
      val ratio = wcagContrastRatio(ink, swatch)
      assertTrue("Dark swatch $token contrast ${"%.2f".format(ratio)}:1 < 4.5:1", ratio >= 4.5)
    }

    lightSwatches.forEach { (token, swatch) ->
      val ink = accessibleInkOn(swatch)
      val ratio = wcagContrastRatio(ink, swatch)
      assertTrue("Light swatch $token contrast ${"%.2f".format(ratio)}:1 < 4.5:1", ratio >= 4.5)
    }
  }

  @Test
  fun metallicModifiers_preserveLayoutSizeAndRenderContentAcrossDarkLightAndRtlLtr() {
    var plainSize = IntSize.Zero
    var rimSize = IntSize.Zero
    var sheenSize = IntSize.Zero

    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
        YawmiTheme(themeMode = AppThemeMode.DARK) {
          Box(
            modifier =
              Modifier.size(120.dp, 64.dp)
                .onSizeChanged { plainSize = it }
                .testTag("plain_box")
          )
          Box(
            modifier =
              Modifier.size(120.dp, 64.dp)
                .metallicRimBorder(shape = RoundedCornerShape(14.dp), width = 1.5.dp)
                .onSizeChanged { rimSize = it }
                .testTag("rim_box_ltr_dark")
          ) {
            Text("Dark LTR Rim", modifier = Modifier.testTag("rim_text_ltr_dark"))
          }
          Box(
            modifier =
              Modifier.size(120.dp, 64.dp)
                .metallicSheenBackground(shape = RoundedCornerShape(14.dp))
                .metallicRimBorder(shape = RoundedCornerShape(14.dp), width = 1.dp)
                .onSizeChanged { sheenSize = it }
                .testTag("sheen_box_ltr_dark")
          ) {
            Text("Dark LTR Sheen", modifier = Modifier.testTag("sheen_text_ltr_dark"))
          }
        }
      }

      ProvideYawmiLocale(language = AppLanguage.ARABIC) {
        YawmiTheme(themeMode = AppThemeMode.LIGHT) {
          Box(
            modifier =
              Modifier.size(100.dp, 56.dp)
                .metallicSheenBackground(shape = CircleShape, intensity = 0.8f)
                .metallicRimBorder(shape = CircleShape, width = 1.dp)
                .testTag("sheen_box_rtl_light")
          ) {
            Text("لمعان نهاري", modifier = Modifier.testTag("sheen_text_rtl_light"))
          }
          Box(
            modifier =
              Modifier.size(80.dp)
                .metallicRimBorder(shape = CircleShape, enabled = false)
                .metallicSheenBackground(
                  shape = CircleShape,
                  baseColor = Color.Transparent,
                  intensity = 0f,
                )
                .testTag("disabled_modifiers_box")
          ) {
            Text("Disabled", modifier = Modifier.testTag("disabled_modifiers_text"))
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    assertEquals(plainSize, rimSize)
    assertEquals(plainSize, sheenSize)
    assertTrue(plainSize.width > 0 && plainSize.height > 0)

    composeTestRule.onNodeWithTag("rim_text_ltr_dark").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sheen_text_ltr_dark").assertIsDisplayed()
    composeTestRule.onNodeWithTag("sheen_text_rtl_light").assertIsDisplayed()
    composeTestRule.onNodeWithTag("disabled_modifiers_text").assertIsDisplayed()
  }

  @Test
  fun categoryManagerSheet_preservesTagsSwatchSelectionAndSaveBehaviorInLightTheme() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = YawmiDatabase.inMemory(context)
    try {
      val container = DefaultAppContainer(context = context, databaseProvider = { db })
      val categoryUseCases = CategoryUseCases(container.categoryRepository, ModifiersTestClock())

      composeTestRule.setContent {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            val categories by
              categoryUseCases.observeActiveCategories().collectAsState(initial = emptyList())
            CategoryManagerSheet(
              categories = categories,
              categoryUseCases = categoryUseCases,
              onDismiss = {},
            )
          }
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("category_manager_sheet").assertIsDisplayed()
      composeTestRule.onNodeWithTag("category_close_btn").assertIsDisplayed()
      composeTestRule.onNodeWithTag("category_empty_text").assertIsDisplayed()

      // Verify selecting every color token displays its checkmark node and preserves tags
      CategoryTokens.COLOR_TOKENS.forEach { token ->
        composeTestRule.onNodeWithTag("category_color_$token").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription(token, useUnmergedTree = true).assertIsDisplayed()
      }

      // Select coral and save a new category to verify save behavior remains intact
      composeTestRule.onNodeWithTag("category_color_coral").performClick()
      composeTestRule.onNodeWithTag("category_name_input").performTextInput("Focus")
      composeTestRule.onNodeWithTag("category_save_btn").performClick()
      composeTestRule.waitForIdle()

      composeTestRule.waitUntil(timeoutMillis = 5_000L) {
        composeTestRule.onAllNodesWithContentDescription("coral", useUnmergedTree = true)
          .fetchSemanticsNodes()
          .isNotEmpty()
      }
      composeTestRule.onNodeWithText("Focus").assertIsDisplayed()

      val saved = runBlocking { container.categoryRepository.observeActiveCategories().first().single() }
      assertEquals("Focus", saved.name)
      assertEquals("coral", saved.colorToken)
    } finally {
      db.close()
    }
  }
}
