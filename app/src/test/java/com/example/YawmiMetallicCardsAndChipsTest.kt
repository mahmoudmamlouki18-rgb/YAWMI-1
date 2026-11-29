package com.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.i18n.ProvideYawmiLocale
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.ui.components.YawmiMetallicCard
import com.example.ui.components.YawmiMetallicCardStyle
import com.example.ui.components.YawmiMetallicCardTokens
import com.example.ui.components.YawmiMetallicChipTokens
import com.example.ui.components.YawmiMetallicFilterChip
import com.example.ui.components.wcagContrastRatio
import com.example.ui.theme.LIGHT_GOLD_TEXT
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.LocalYawmiSemanticColors
import com.example.ui.theme.YawmiDarkMetallicPalette
import com.example.ui.theme.YawmiLightMetallicPalette
import com.example.ui.theme.YawmiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YawmiMetallicCardsAndChipsTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun metallicCard_threeStylesDistinctAndAccessibleInDarkAndLight() {
    var darkSubtleInk = Color.Unspecified
    var darkElevatedInk = Color.Unspecified
    var darkGoldInk = Color.Unspecified
    var darkSurface = Color.Unspecified
    var darkSurfaceContainer = Color.Unspecified

    var lightSubtleInk = Color.Unspecified
    var lightElevatedInk = Color.Unspecified
    var lightGoldInk = Color.Unspecified
    var lightSurface = Color.Unspecified
    var lightSecondaryText = Color.Unspecified
    var lightGoldPrimary = Color.Unspecified

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        YawmiTheme(themeMode = AppThemeMode.DARK) {
          darkSurface = MaterialTheme.colorScheme.surface
          darkSurfaceContainer = MaterialTheme.colorScheme.surfaceContainer

          YawmiMetallicCard(
            style = YawmiMetallicCardStyle.SUBTLE,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.testTag("card_dark_subtle"),
          ) {
            darkSubtleInk = LocalContentColor.current
            Text("Dark Subtle Card")
          }

          YawmiMetallicCard(
            style = YawmiMetallicCardStyle.ELEVATED_SHEEN,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.testTag("card_dark_elevated"),
          ) {
            darkElevatedInk = LocalContentColor.current
            Text("Dark Elevated Sheen")
          }

          YawmiMetallicCard(
            style = YawmiMetallicCardStyle.GOLD_ACCENTED,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.testTag("card_dark_gold"),
          ) {
            darkGoldInk = LocalContentColor.current
            Text("Dark Gold Accented")
          }
        }

        YawmiTheme(themeMode = AppThemeMode.LIGHT) {
          lightSurface = MaterialTheme.colorScheme.surface
          lightSecondaryText = MaterialTheme.colorScheme.onSurfaceVariant
          lightGoldPrimary = MaterialTheme.colorScheme.primary

          YawmiMetallicCard(
            style = YawmiMetallicCardStyle.SUBTLE,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.testTag("card_light_subtle"),
          ) {
            lightSubtleInk = LocalContentColor.current
            Text("Light Subtle Card")
          }

          YawmiMetallicCard(
            style = YawmiMetallicCardStyle.ELEVATED_SHEEN,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.testTag("card_light_elevated"),
          ) {
            lightElevatedInk = LocalContentColor.current
            Text("Light Elevated Sheen")
          }

          YawmiMetallicCard(
            style = YawmiMetallicCardStyle.GOLD_ACCENTED,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.testTag("card_light_gold"),
          ) {
            lightGoldInk = LocalContentColor.current
            Text("Light Gold Accented")
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    listOf(
      "card_dark_subtle",
      "card_dark_elevated",
      "card_dark_gold",
      "card_light_subtle",
      "card_light_elevated",
      "card_light_gold",
    ).forEach { tag ->
      composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    // Visual hierarchy separation: GOLD_ACCENTED has distinct ink from SUBTLE, and multi-stop gradients differ
    assertNotEquals(darkSubtleInk, darkGoldInk)
    assertNotEquals(darkSurface, darkSurfaceContainer)
    assertEquals(3, YawmiMetallicCardStyle.entries.size)
    assertTrue(YawmiMetallicCardTokens.DarkGoldAccentedStops.distinct().size >= 3)
    assertTrue(YawmiMetallicCardTokens.LightGoldAccentedStops.distinct().size >= 3)
    assertTrue(YawmiDarkMetallicPalette.rimStops.distinct().size >= 3)
    assertTrue(YawmiLightMetallicPalette.rimStops.distinct().size >= 3)

    // WCAG >= 4.5:1 across SUBTLE & ELEVATED_SHEEN
    assertTrue(wcagContrastRatio(darkSubtleInk, darkSurface) >= 4.5)
    assertTrue(wcagContrastRatio(darkElevatedInk, darkSurfaceContainer) >= 4.5)
    assertTrue(wcagContrastRatio(lightSubtleInk, lightSurface) >= 4.5)
    assertTrue(wcagContrastRatio(lightElevatedInk, lightSurface) >= 4.5)

    // WCAG >= 4.5:1 across EVERY stop of GOLD_ACCENTED (primary ink, secondary text, gold accent text)
    YawmiMetallicCardTokens.DarkGoldAccentedStops.forEachIndexed { idx, stop ->
      assertTrue(
        "Dark GOLD_ACCENTED stop[$idx] contrast < 4.5:1",
        wcagContrastRatio(darkGoldInk, stop) >= 4.5,
      )
    }
    YawmiMetallicCardTokens.LightGoldAccentedStops.forEachIndexed { idx, stop ->
      assertTrue(
        "Light GOLD_ACCENTED primary ink stop[$idx] contrast < 4.5:1",
        wcagContrastRatio(lightGoldInk, stop) >= 4.5,
      )
      assertTrue(
        "Light GOLD_ACCENTED secondary text stop[$idx] contrast < 4.5:1",
        wcagContrastRatio(lightSecondaryText, stop) >= 4.5,
      )
      assertTrue(
        "Light GOLD_ACCENTED gold label stop[$idx] contrast < 4.5:1",
        wcagContrastRatio(lightGoldPrimary, stop) >= 4.5,
      )
    }
    assertEquals(LIGHT_GOLD_TEXT, lightGoldPrimary)
  }

  @Test
  fun metallicCard_supportsRtlLtrDynamicHeightAndOptionalClick() {
    var clickableCount = 0
    var disabledClickCount = 0
    var shortCardHeightPx = 0
    var longCardHeightPx = 0
    lateinit var ltrDir: LayoutDirection
    lateinit var rtlDir: LayoutDirection
    lateinit var ltrRim: Brush
    lateinit var rtlRim: Brush

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            ltrDir = LocalLayoutDirection.current
            ltrRim = LocalYawmiMetallicPalette.current.rimBrush(ltrDir)

            YawmiMetallicCard(
              style = YawmiMetallicCardStyle.ELEVATED_SHEEN,
              contentPadding = PaddingValues(12.dp),
              modifier =
                Modifier
                  .width(180.dp)
                  .onSizeChanged { shortCardHeightPx = it.height }
                  .testTag("card_short"),
            ) {
              Text("Short")
            }

            YawmiMetallicCard(
              style = YawmiMetallicCardStyle.ELEVATED_SHEEN,
              contentPadding = PaddingValues(12.dp),
              modifier =
                Modifier
                  .width(180.dp)
                  .onSizeChanged { longCardHeightPx = it.height }
                  .testTag("card_long"),
            ) {
              Text("First summary line\nSecond detail line\nThird wrapped line\nFourth footer line")
              Box(modifier = Modifier.padding(top = 8.dp).size(32.dp))
            }
          }
        }

        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            val semantic = LocalYawmiSemanticColors.current
            rtlDir = LocalLayoutDirection.current
            rtlRim = LocalYawmiMetallicPalette.current.rimBrush(rtlDir)

            YawmiMetallicCard(
              style = YawmiMetallicCardStyle.GOLD_ACCENTED,
              onClick = { clickableCount++ },
              contentPadding = PaddingValues(12.dp),
              modifier = Modifier.testTag("card_clickable_rtl"),
            ) {
              Text("بطاقة قابلة للنقر")
            }

            YawmiMetallicCard(
              style = YawmiMetallicCardStyle.SUBTLE,
              onClick = { disabledClickCount++ },
              enabled = false,
              borderColorOverride = semantic.overdue,
              contentPadding = PaddingValues(12.dp),
              modifier = Modifier.testTag("card_disabled_override"),
            ) {
              Text("بطاقة معطلة")
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    // LTR vs RTL direction & gradient mirroring
    assertEquals(LayoutDirection.Ltr, ltrDir)
    assertEquals(LayoutDirection.Rtl, rtlDir)
    assertNotEquals(ltrRim, rtlRim)

    // Dynamic height grows for longer wrapped content
    assertTrue(
      "Expected longCardHeightPx ($longCardHeightPx) > shortCardHeightPx ($shortCardHeightPx)",
      longCardHeightPx > shortCardHeightPx,
    )

    // Non-clickable card should have no Role.Button semantics
    val staticSemantics = composeTestRule.onNodeWithTag("card_short").fetchSemanticsNode().config
    assertNull(staticSemantics.getOrNull(SemanticsProperties.Role))

    // Clickable card enforces min 48.dp touch height and Role.Button
    val clickableCard = composeTestRule.onNodeWithTag("card_clickable_rtl")
    clickableCard.assertIsDisplayed()
    clickableCard.assertIsEnabled()
    clickableCard.assertHeightIsAtLeast(48.dp)
    clickableCard.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    clickableCard.performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, clickableCount)

    // Disabled clickable card ignores click
    val disabledCard = composeTestRule.onNodeWithTag("card_disabled_override")
    disabledCard.assertIsNotEnabled()
    disabledCard.assertHeightIsAtLeast(48.dp)
    disabledCard.performClick()
    composeTestRule.waitForIdle()
    assertEquals(0, disabledClickCount)
  }

  @Test
  fun metallicFilterChip_togglesSelectionRespectsDisabledMinTouchTargetAndContrast() {
    var toggleCalls by mutableIntStateOf(0)
    var disabledCalls = 0
    var darkSelectedInk = Color.Unspecified
    var darkUnselectedInk = Color.Unspecified
    var darkDisabledInk = Color.Unspecified
    var darkUnselectedBg = Color.Unspecified
    var darkDisabledBg = Color.Unspecified

    var lightSelectedInk = Color.Unspecified
    var lightUnselectedInk = Color.Unspecified
    var lightDisabledInk = Color.Unspecified
    var lightUnselectedBg = Color.Unspecified
    var lightDisabledBg = Color.Unspecified

    lateinit var ltrDir: LayoutDirection
    lateinit var rtlDir: LayoutDirection
    lateinit var ltrRim: Brush
    lateinit var rtlRim: Brush

    composeTestRule.setContent {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          YawmiTheme(themeMode = AppThemeMode.DARK) {
            var isSelected by remember { mutableStateOf(false) }
            ltrDir = LocalLayoutDirection.current
            ltrRim = LocalYawmiMetallicPalette.current.rimBrush(ltrDir)
            darkUnselectedBg = MaterialTheme.colorScheme.surface
            darkDisabledBg = MaterialTheme.colorScheme.surfaceContainerLow

            YawmiMetallicFilterChip(
              selected = isSelected,
              onSelectedChange = { next ->
                isSelected = next
                toggleCalls++
              },
              modifier = Modifier.testTag("chip_dark_toggle"),
            ) {
              if (isSelected) {
                darkSelectedInk = LocalContentColor.current
              } else {
                darkUnselectedInk = LocalContentColor.current
              }
              Text("Today")
            }

            YawmiMetallicFilterChip(
              selected = false,
              onSelectedChange = { disabledCalls++ },
              enabled = false,
              modifier = Modifier.testTag("chip_dark_disabled"),
            ) {
              darkDisabledInk = LocalContentColor.current
              Text("Archived")
            }
          }
        }

        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          YawmiTheme(themeMode = AppThemeMode.LIGHT) {
            rtlDir = LocalLayoutDirection.current
            rtlRim = LocalYawmiMetallicPalette.current.rimBrush(rtlDir)
            lightUnselectedBg = MaterialTheme.colorScheme.surface
            lightDisabledBg = MaterialTheme.colorScheme.surfaceContainerLow

            YawmiMetallicFilterChip(
              selected = true,
              onSelectedChange = {},
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Star,
                  contentDescription = "أيقونة التصفية",
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier.testTag("chip_light_selected_rtl"),
            ) {
              lightSelectedInk = LocalContentColor.current
              Text("مهمة")
            }

            YawmiMetallicFilterChip(
              selected = false,
              onSelectedChange = {},
              modifier = Modifier.testTag("chip_light_unselected_rtl"),
            ) {
              lightUnselectedInk = LocalContentColor.current
              Text("الكل")
            }

            YawmiMetallicFilterChip(
              selected = false,
              onSelectedChange = { disabledCalls++ },
              enabled = false,
              modifier = Modifier.testTag("chip_light_disabled_rtl"),
            ) {
              lightDisabledInk = LocalContentColor.current
              Text("معطل")
            }
          }
        }
      }
    }
    composeTestRule.waitForIdle()

    assertEquals(LayoutDirection.Ltr, ltrDir)
    assertEquals(LayoutDirection.Rtl, rtlDir)
    assertNotEquals(ltrRim, rtlRim)

    val toggleChip = composeTestRule.onNodeWithTag("chip_dark_toggle")
    toggleChip.assertIsDisplayed()
    toggleChip.assertIsEnabled()
    toggleChip.assertIsNotSelected()
    toggleChip.assertHeightIsAtLeast(48.dp)
    toggleChip.assertWidthIsAtLeast(48.dp)
    toggleChip.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
    composeTestRule.onNodeWithText("Today").assertIsDisplayed()

    // Toggle false -> true
    toggleChip.performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, toggleCalls)
    toggleChip.assertIsSelected()

    // Toggle true -> false
    toggleChip.performClick()
    composeTestRule.waitForIdle()
    assertEquals(2, toggleCalls)
    toggleChip.assertIsNotSelected()

    // Leading icon & Arabic RTL chip
    val lightSelectedChip = composeTestRule.onNodeWithTag("chip_light_selected_rtl")
    lightSelectedChip.assertIsDisplayed()
    lightSelectedChip.assertIsSelected()
    lightSelectedChip.assertHeightIsAtLeast(48.dp)
    composeTestRule.onNodeWithContentDescription("أيقونة التصفية").assertIsDisplayed()
    composeTestRule.onNodeWithText("مهمة").assertIsDisplayed()

    // Disabled chips ignore clicks and meet >= 48.dp touch target
    val darkDisabledChip = composeTestRule.onNodeWithTag("chip_dark_disabled")
    darkDisabledChip.assertIsNotEnabled()
    darkDisabledChip.assertHeightIsAtLeast(48.dp)
    darkDisabledChip.performClick()

    val lightDisabledChip = composeTestRule.onNodeWithTag("chip_light_disabled_rtl")
    lightDisabledChip.assertIsNotEnabled()
    lightDisabledChip.assertHeightIsAtLeast(48.dp)
    lightDisabledChip.performClick()
    composeTestRule.waitForIdle()
    assertEquals(0, disabledCalls)

    // WCAG contrast checks across every selected stop, unselected, and disabled state
    assertFalse(darkSelectedInk == Color.Unspecified)
    assertFalse(darkUnselectedInk == Color.Unspecified)
    YawmiMetallicChipTokens.DarkSelectedStops.forEachIndexed { idx, stop ->
      assertTrue(
        "Dark selected chip stop[$idx] contrast < 4.5:1",
        wcagContrastRatio(darkSelectedInk, stop) >= 4.5,
      )
    }
    YawmiMetallicChipTokens.LightSelectedStops.forEachIndexed { idx, stop ->
      assertTrue(
        "Light selected chip stop[$idx] contrast < 4.5:1",
        wcagContrastRatio(lightSelectedInk, stop) >= 4.5,
      )
    }
    assertTrue(wcagContrastRatio(darkUnselectedInk, darkUnselectedBg) >= 4.5)
    assertTrue(wcagContrastRatio(lightUnselectedInk, lightUnselectedBg) >= 4.5)
    assertTrue(wcagContrastRatio(darkDisabledInk, darkDisabledBg) >= 4.5)
    assertTrue(wcagContrastRatio(lightDisabledInk, lightDisabledBg) >= 4.5)
  }
}
