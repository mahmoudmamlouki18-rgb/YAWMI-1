package com.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.i18n.ProvideYawmiLocale
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.ui.components.YawmiMetallicProgressRing
import com.example.ui.components.YawmiMetallicProgressTokens
import com.example.ui.components.computeProgressRingDrawSpec
import com.example.ui.components.computeProgressSweepAngle
import com.example.ui.components.formatProgressPercentage
import com.example.ui.components.sanitizeProgress
import com.example.ui.components.wcagContrastRatio
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.LIGHT_GOLD_TEXT
import com.example.ui.theme.YawmiTheme
import java.util.Locale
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
class YawmiMetallicProgressTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun progressCalculationsAndDrawingSpec_sanitizeAllNormalAndEdgeInputs() {
    assertEquals(0f, sanitizeProgress(0f), 1e-6f)
    assertEquals(0.25f, sanitizeProgress(0.25f), 1e-6f)
    assertEquals(0.5f, sanitizeProgress(0.5f), 1e-6f)
    assertEquals(0.75f, sanitizeProgress(0.75f), 1e-6f)
    assertEquals(1f, sanitizeProgress(1f), 1e-6f)
    assertEquals(0f, sanitizeProgress(-0.4f), 1e-6f)
    assertEquals(1f, sanitizeProgress(1.6f), 1e-6f)
    assertEquals(0f, sanitizeProgress(Float.NaN), 1e-6f)
    assertEquals(1f, sanitizeProgress(Float.POSITIVE_INFINITY), 1e-6f)
    assertEquals(0f, sanitizeProgress(Float.NEGATIVE_INFINITY), 1e-6f)

    // Drawing spec verification for 0%, 50%, 100%, and edge values
    val zeroSpec = computeProgressRingDrawSpec(0f)
    assertFalse(zeroSpec.drawsActiveArc)
    assertFalse(zeroSpec.isFullCircle)
    assertEquals(0f, zeroSpec.sweepAngleDegrees, 1e-6f)

    val quarterSpec = computeProgressRingDrawSpec(0.25f)
    assertTrue(quarterSpec.drawsActiveArc)
    assertFalse(quarterSpec.isFullCircle)
    assertEquals(90f, quarterSpec.sweepAngleDegrees, 1e-6f)
    assertEquals(StrokeCap.Round, quarterSpec.strokeCap)

    val halfSpec = computeProgressRingDrawSpec(0.5f)
    assertTrue(halfSpec.drawsActiveArc)
    assertFalse(halfSpec.isFullCircle)
    assertEquals(180f, halfSpec.sweepAngleDegrees, 1e-6f)
    assertEquals(StrokeCap.Round, halfSpec.strokeCap)

    val threeQuarterSpec = computeProgressRingDrawSpec(0.75f)
    assertTrue(threeQuarterSpec.drawsActiveArc)
    assertEquals(270f, threeQuarterSpec.sweepAngleDegrees, 1e-6f)
    assertEquals(StrokeCap.Round, threeQuarterSpec.strokeCap)

    val fullSpec = computeProgressRingDrawSpec(1f)
    assertTrue(fullSpec.drawsActiveArc)
    assertTrue(fullSpec.isFullCircle)
    assertEquals(360f, fullSpec.sweepAngleDegrees, 1e-6f)
    assertEquals(StrokeCap.Butt, fullSpec.strokeCap)

    assertEquals(0f, computeProgressSweepAngle(-1f), 1e-6f)
    assertEquals(360f, computeProgressSweepAngle(2f), 1e-6f)
    assertEquals(0f, computeProgressSweepAngle(Float.NaN), 1e-6f)
    assertEquals(360f, computeProgressSweepAngle(Float.POSITIVE_INFINITY), 1e-6f)
    assertEquals(0f, computeProgressSweepAngle(Float.NEGATIVE_INFINITY), 1e-6f)

    // Multi-stop metallic arc stops check
    assertTrue(YawmiMetallicProgressTokens.ActiveArcStops.distinct().size >= 4)
  }

  @Test
  fun progressRing_rendersAndExposesBoundedAccessibilitySemanticsAcrossAllValues() {
    val cases =
      listOf(
        "ring_0" to (0f to 0f),
        "ring_25" to (0.25f to 0.25f),
        "ring_50" to (0.5f to 0.5f),
        "ring_75" to (0.75f to 0.75f),
        "ring_100" to (1f to 1f),
        "ring_negative" to (-0.5f to 0f),
        "ring_over_one" to (1.8f to 1f),
        "ring_nan" to (Float.NaN to 0f),
        "ring_pos_inf" to (Float.POSITIVE_INFINITY to 1f),
        "ring_neg_inf" to (Float.NEGATIVE_INFINITY to 0f),
      )

    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
        YawmiTheme(themeMode = AppThemeMode.DARK) {
          Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            cases.chunked(5).forEach { rowCases ->
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowCases.forEach { (tag, pair) ->
                  YawmiMetallicProgressRing(
                    progress = pair.first,
                    size = 64.dp,
                    strokeWidth = 6.dp,
                    modifier = Modifier.testTag(tag),
                  )
                }
              }
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    cases.forEach { (tag, pair) ->
      val expectedSanitized = pair.second
      val node = composeTestRule.onNodeWithTag(tag)
      node.assertIsDisplayed()
      node.assert(hasProgressBarRangeInfo(ProgressBarRangeInfo(expectedSanitized, 0f..1f)))
      val rangeInfo =
        node.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
      assertEquals(ProgressBarRangeInfo(expectedSanitized, 0f..1f), rangeInfo)
    }

    // Rendered percentages reflect clamped/sanitized values (including localized 0% and 100%)
    val englishLocale = Locale.forLanguageTag(AppLanguage.ENGLISH.tag)
    val englishZero = formatProgressPercentage(0f, englishLocale)
    val englishQuarter = formatProgressPercentage(0.25f, englishLocale)
    val englishHalf = formatProgressPercentage(0.5f, englishLocale)
    val englishThreeQuarter = formatProgressPercentage(0.75f, englishLocale)
    val englishHundred = formatProgressPercentage(1f, englishLocale)

    composeTestRule.onAllNodesWithText(englishZero).assertCountEquals(4)
    composeTestRule.onNodeWithText(englishQuarter).assertIsDisplayed()
    composeTestRule.onNodeWithText(englishHalf).assertIsDisplayed()
    composeTestRule.onNodeWithText(englishThreeQuarter).assertIsDisplayed()
    composeTestRule.onAllNodesWithText(englishHundred).assertCountEquals(3)
  }

  @Test
  fun progressRing_supportsDarkLightRtlLtrAndContrast() {
    lateinit var darkLtrDir: LayoutDirection
    lateinit var darkRtlDir: LayoutDirection
    lateinit var lightLtrDir: LayoutDirection
    lateinit var lightRtlDir: LayoutDirection

    var darkPercentColor = Color.Unspecified
    var darkSurface = Color.Unspecified
    var darkLabelColor = Color.Unspecified
    var lightPercentColor = Color.Unspecified
    var lightSurface = Color.Unspecified
    var lightLabelColor = Color.Unspecified

    val arabicLocale = Locale.forLanguageTag(AppLanguage.ARABIC.tag)
    val englishLocale = Locale.forLanguageTag(AppLanguage.ENGLISH.tag)
    val arabicZero = formatProgressPercentage(0f, arabicLocale)
    val arabicFifty = formatProgressPercentage(0.5f, arabicLocale)
    val englishFifty = formatProgressPercentage(0.5f, englishLocale)
    val englishHundred = formatProgressPercentage(1f, englishLocale)

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            darkLtrDir = LocalLayoutDirection.current
            darkSurface = MaterialTheme.colorScheme.surface
            darkPercentColor = MaterialTheme.colorScheme.primary
            darkLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            YawmiMetallicProgressRing(
              progress = 0.5f,
              label = "Daily",
              modifier = Modifier.testTag("ring_dark_ltr"),
            )
          }
        }

        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            darkRtlDir = LocalLayoutDirection.current
            YawmiMetallicProgressRing(
              progress = 0.5f,
              label = "اليوم",
              modifier = Modifier.testTag("ring_dark_rtl"),
            )
          }
        }

        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            lightLtrDir = LocalLayoutDirection.current
            lightSurface = MaterialTheme.colorScheme.surface
            lightPercentColor = MaterialTheme.colorScheme.primary
            lightLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            YawmiMetallicProgressRing(
              progress = 1f,
              label = "Done",
              contentDescription = "Completed 100 percent",
              modifier = Modifier.testTag("ring_light_ltr"),
            )
          }
        }

        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            lightRtlDir = LocalLayoutDirection.current
            YawmiMetallicProgressRing(
              progress = 0f,
              contentDescription = "تقدم صفر بالمائة",
              modifier = Modifier.testTag("ring_light_rtl"),
            )
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    assertEquals(LayoutDirection.Ltr, darkLtrDir)
    assertEquals(LayoutDirection.Rtl, darkRtlDir)
    assertEquals(LayoutDirection.Ltr, lightLtrDir)
    assertEquals(LayoutDirection.Rtl, lightRtlDir)

    composeTestRule.onNodeWithTag("ring_dark_ltr").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_dark_ltr").assertContentDescriptionEquals("Daily: $englishFifty")
    composeTestRule.onNodeWithTag("ring_dark_rtl").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_dark_rtl").assertContentDescriptionEquals("اليوم: $arabicFifty")
    composeTestRule.onNodeWithTag("ring_light_ltr").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_light_ltr").assertContentDescriptionEquals("Completed 100 percent")
    composeTestRule.onNodeWithTag("ring_light_rtl").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_light_rtl").assertContentDescriptionEquals("تقدم صفر بالمائة")

    composeTestRule.onNodeWithText("Daily").assertIsDisplayed()
    composeTestRule.onNodeWithText("اليوم").assertIsDisplayed()
    composeTestRule.onNodeWithText("Done").assertIsDisplayed()
    composeTestRule.onNodeWithText(englishFifty).assertIsDisplayed()
    composeTestRule.onNodeWithText(arabicFifty).assertIsDisplayed()
    composeTestRule.onNodeWithText(englishHundred).assertIsDisplayed()
    composeTestRule.onNodeWithText(arabicZero).assertIsDisplayed()

    // Ensure Light theme never uses bright gold on light surface; verifies WCAG AA >= 4.5:1
    assertEquals(GOLD_BASE, darkPercentColor)
    assertEquals(LIGHT_GOLD_TEXT, lightPercentColor)
    assertTrue(wcagContrastRatio(darkPercentColor, darkSurface) >= 4.5)
    assertTrue(wcagContrastRatio(darkLabelColor, darkSurface) >= 4.5)
    assertTrue(wcagContrastRatio(lightPercentColor, lightSurface) >= 4.5)
    assertTrue(wcagContrastRatio(lightLabelColor, lightSurface) >= 4.5)
  }

  @Test
  fun progressRing_supportsHiddenPercentageAndCustomCenterContentWithoutOverlay() {
    var customInkDark = Color.Unspecified
    var darkSurface = Color.Unspecified
    var customInkLight = Color.Unspecified
    var lightSurface = Color.Unspecified

    composeTestRule.setContent {
      ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            darkSurface = MaterialTheme.colorScheme.surface
            YawmiMetallicProgressRing(
              progress = 0.65f,
              showPercentage = false,
              modifier = Modifier.testTag("ring_hidden_percent"),
            )

            YawmiMetallicProgressRing(
              progress = 0.75f,
              showPercentage = true,
              modifier = Modifier.testTag("ring_custom_dark"),
            ) {
              customInkDark = LocalContentColor.current
              Text("3/4")
            }
          }

          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            lightSurface = MaterialTheme.colorScheme.surface
            YawmiMetallicProgressRing(
              progress = 0.5f,
              showPercentage = true,
              modifier = Modifier.testTag("ring_custom_light"),
            ) {
              customInkLight = LocalContentColor.current
              Text("2/4")
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("ring_hidden_percent").assertIsDisplayed()
    composeTestRule.onNodeWithText("65%").assertDoesNotExist()

    composeTestRule.onNodeWithTag("ring_custom_dark").assertIsDisplayed()
    composeTestRule.onNodeWithText("3/4").assertIsDisplayed()
    composeTestRule.onNodeWithText("75%").assertDoesNotExist()

    composeTestRule.onNodeWithTag("ring_custom_light").assertIsDisplayed()
    composeTestRule.onNodeWithText("2/4").assertIsDisplayed()
    composeTestRule.onNodeWithText("50%").assertDoesNotExist()

    assertTrue(wcagContrastRatio(customInkDark, darkSurface) >= 4.5)
    assertTrue(wcagContrastRatio(customInkLight, lightSurface) >= 4.5)
  }

  @Test
  fun progressRing_ellipsizesLongLabelWithoutBreakingRingBounds() {
    val longEnglishLabel =
      "Daily Productivity Goal Completion Summary With Very Long Unbroken Title Text"
    val longArabicLabel =
      "ملخص إنجاز أهداف الإنتاجية اليومية بالكامل مع نص طويل جداً لاختبار علامة الحذف"

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            YawmiMetallicProgressRing(
              progress = 0.5f,
              size = 64.dp,
              strokeWidth = 6.dp,
              label = longEnglishLabel,
              modifier = Modifier.testTag("ring_long_label_ltr"),
            )
          }
        }
        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            YawmiMetallicProgressRing(
              progress = 1f,
              size = 64.dp,
              strokeWidth = 6.dp,
              label = longArabicLabel,
              modifier = Modifier.testTag("ring_long_label_rtl"),
            )
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    val ltrRing = composeTestRule.onNodeWithTag("ring_long_label_ltr")
    ltrRing.assertIsDisplayed()
    ltrRing.assertWidthIsEqualTo(64.dp)
    ltrRing.assertHeightIsEqualTo(64.dp)
    val ltrRingWidth = ltrRing.fetchSemanticsNode().size.width

    val rtlRing = composeTestRule.onNodeWithTag("ring_long_label_rtl")
    rtlRing.assertIsDisplayed()
    rtlRing.assertWidthIsEqualTo(64.dp)
    rtlRing.assertHeightIsEqualTo(64.dp)
    val rtlRingWidth = rtlRing.fetchSemanticsNode().size.width

    val englishLabelNode = composeTestRule.onNodeWithText(longEnglishLabel, useUnmergedTree = true)
    englishLabelNode.assertIsDisplayed()
    val englishLayoutResults = mutableListOf<TextLayoutResult>()
    val englishAction =
      englishLabelNode.fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)
    assertTrue(
      "Expected GetTextLayoutResult on English label",
      englishAction?.action?.invoke(englishLayoutResults) == true,
    )
    val englishLayout = englishLayoutResults.single()
    assertEquals(TextOverflow.Ellipsis, englishLayout.layoutInput.overflow)
    assertEquals(1, englishLayout.layoutInput.maxLines)
    assertFalse(englishLayout.layoutInput.softWrap)
    assertEquals(1, englishLayout.lineCount)
    assertTrue(
      "Expected English label width (${englishLayout.size.width}) <= ring width ($ltrRingWidth)",
      englishLayout.size.width <= ltrRingWidth,
    )

    val arabicLabelNode = composeTestRule.onNodeWithText(longArabicLabel, useUnmergedTree = true)
    arabicLabelNode.assertIsDisplayed()
    val arabicLayoutResults = mutableListOf<TextLayoutResult>()
    val arabicAction =
      arabicLabelNode.fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)
    assertTrue(
      "Expected GetTextLayoutResult on Arabic label",
      arabicAction?.action?.invoke(arabicLayoutResults) == true,
    )
    val arabicLayout = arabicLayoutResults.single()
    assertEquals(TextOverflow.Ellipsis, arabicLayout.layoutInput.overflow)
    assertEquals(1, arabicLayout.layoutInput.maxLines)
    assertFalse(arabicLayout.layoutInput.softWrap)
    assertEquals(1, arabicLayout.lineCount)
    assertTrue(
      "Expected Arabic label width (${arabicLayout.size.width}) <= ring width ($rtlRingWidth)",
      arabicLayout.size.width <= rtlRingWidth,
    )
  }
}
