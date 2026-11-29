package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.example.core.i18n.ProvideYawmiLocale
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppThemeMode
import com.example.ui.theme.DarkAmberContainer
import com.example.ui.theme.DarkAmberPrimary
import com.example.ui.theme.DarkOnAmber
import com.example.ui.theme.DarkOnAmberContainer
import com.example.ui.theme.DarkOverdue
import com.example.ui.theme.DarkSecondarySand
import com.example.ui.theme.DarkSuccess
import com.example.ui.theme.GOLD_ANTIQUE
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.GOLD_INK
import com.example.ui.theme.LIGHT_GOLD_TEXT
import com.example.ui.theme.LightAmberContainer
import com.example.ui.theme.LightAmberPrimary
import com.example.ui.theme.LightOnAmber
import com.example.ui.theme.LightOnAmberContainer
import com.example.ui.theme.LightOverdue
import com.example.ui.theme.LightSecondaryBronze
import com.example.ui.theme.LightSuccess
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.LocalYawmiSemanticColors
import com.example.ui.theme.YawmiDarkColorScheme
import com.example.ui.theme.YawmiDarkMetallicPalette
import com.example.ui.theme.YawmiLightColorScheme
import com.example.ui.theme.YawmiLightMetallicPalette
import com.example.ui.theme.YawmiMetallicPalette
import com.example.ui.theme.YawmiSemanticColors
import com.example.ui.theme.YawmiTheme
import com.example.ui.theme.rememberMetallicFoilBrush
import com.example.ui.theme.rememberMetallicHorizontalFoilBrush
import com.example.ui.theme.rememberMetallicRimBrush
import com.example.ui.theme.rememberMetallicSheenBrush
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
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
class MetallicGoldThemeContrastTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun linearizeChannel(channel: Float): Double {
    val c = channel.toDouble()
    return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
  }

  private fun relativeLuminance(color: Color): Double {
    val r = linearizeChannel(color.red)
    val g = linearizeChannel(color.green)
    val b = linearizeChannel(color.blue)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
  }

  private fun contrastRatio(foreground: Color, background: Color): Double {
    val l1 = relativeLuminance(foreground)
    val l2 = relativeLuminance(background)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
  }

  private fun assertWcagAa(label: String, foreground: Color, background: Color, minimum: Double = 4.5) {
    val ratio = contrastRatio(foreground, background)
    assertTrue(
      "$label contrast ratio ${"%.2f".format(ratio)}:1 is below $minimum:1",
      ratio >= minimum,
    )
  }

  @Test
  fun darkScheme_meetsWcagAaContrastAcrossAllSemanticPairs() {
    val scheme = YawmiDarkColorScheme

    assertEquals(GOLD_BASE, scheme.primary)
    assertEquals(GOLD_INK, scheme.onPrimary)

    assertWcagAa("Dark onPrimary vs primary", scheme.onPrimary, scheme.primary)
    assertWcagAa("Dark primary vs background", scheme.primary, scheme.background)
    assertWcagAa("Dark primary vs surface", scheme.primary, scheme.surface)
    assertWcagAa("Dark primary vs surfaceVariant", scheme.primary, scheme.surfaceVariant)
    assertWcagAa("Dark primary vs surfaceContainerHigh", scheme.primary, scheme.surfaceContainerHigh)

    assertWcagAa("Dark onBackground vs background", scheme.onBackground, scheme.background)
    assertWcagAa("Dark onSurface vs surface", scheme.onSurface, scheme.surface)
    assertWcagAa("Dark onSurface vs surfaceVariant", scheme.onSurface, scheme.surfaceVariant)
    assertWcagAa("Dark onSurface vs surfaceContainerHigh", scheme.onSurface, scheme.surfaceContainerHigh)

    assertWcagAa("Dark onSurfaceVariant vs background", scheme.onSurfaceVariant, scheme.background)
    assertWcagAa("Dark onSurfaceVariant vs surface", scheme.onSurfaceVariant, scheme.surface)
    assertWcagAa("Dark onSurfaceVariant vs surfaceVariant", scheme.onSurfaceVariant, scheme.surfaceVariant)
    assertWcagAa("Dark onSurfaceVariant vs surfaceContainerHigh", scheme.onSurfaceVariant, scheme.surfaceContainerHigh)

    assertWcagAa("Dark onPrimaryContainer vs primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer)
    assertWcagAa("Dark secondary vs surface", scheme.secondary, scheme.surface)
    assertWcagAa("Dark onSecondary vs secondary", scheme.onSecondary, scheme.secondary)
    assertWcagAa("Dark tertiary vs surface", scheme.tertiary, scheme.surface)
    assertWcagAa("Dark onTertiary vs tertiary", scheme.onTertiary, scheme.tertiary)
    assertWcagAa("Dark error vs surface", scheme.error, scheme.surface)
    assertWcagAa("Dark onError vs error", scheme.onError, scheme.error)
    assertWcagAa("Dark onErrorContainer vs errorContainer", scheme.onErrorContainer, scheme.errorContainer)
  }

  @Test
  fun lightScheme_meetsWcagAaContrastAcrossAllSemanticPairs() {
    val scheme = YawmiLightColorScheme

    assertEquals(LIGHT_GOLD_TEXT, scheme.primary)
    assertEquals(Color.White, scheme.onPrimary)

    assertWcagAa("Light onPrimary vs primary", scheme.onPrimary, scheme.primary)
    assertWcagAa("Light primary vs background", scheme.primary, scheme.background)
    assertWcagAa("Light primary vs surface", scheme.primary, scheme.surface)
    assertWcagAa("Light primary vs surfaceVariant", scheme.primary, scheme.surfaceVariant)
    assertWcagAa("Light primary vs primaryContainer", scheme.primary, scheme.primaryContainer)
    assertWcagAa("Light primary vs surfaceContainerHigh (UI/Large)", scheme.primary, scheme.surfaceContainerHigh, minimum = 3.0)

    assertWcagAa("Light onBackground vs background", scheme.onBackground, scheme.background)
    assertWcagAa("Light onSurface vs surface", scheme.onSurface, scheme.surface)
    assertWcagAa("Light onSurface vs surfaceVariant", scheme.onSurface, scheme.surfaceVariant)
    assertWcagAa("Light onSurface vs surfaceContainerHigh", scheme.onSurface, scheme.surfaceContainerHigh)

    assertWcagAa("Light onSurfaceVariant vs background", scheme.onSurfaceVariant, scheme.background)
    assertWcagAa("Light onSurfaceVariant vs surface", scheme.onSurfaceVariant, scheme.surface)
    assertWcagAa("Light onSurfaceVariant vs surfaceVariant", scheme.onSurfaceVariant, scheme.surfaceVariant)
    assertWcagAa("Light onSurfaceVariant vs surfaceContainerHigh", scheme.onSurfaceVariant, scheme.surfaceContainerHigh)

    assertWcagAa("Light onPrimaryContainer vs primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer)
    assertWcagAa("Light secondary vs background", scheme.secondary, scheme.background)
    assertWcagAa("Light secondary vs surface", scheme.secondary, scheme.surface)
    assertWcagAa("Light secondary vs surfaceVariant", scheme.secondary, scheme.surfaceVariant)
    assertWcagAa("Light onSecondary vs secondary", scheme.onSecondary, scheme.secondary)
    assertWcagAa("Light error vs surface", scheme.error, scheme.surface)
    assertWcagAa("Light onError vs error", scheme.onError, scheme.error)
    assertWcagAa("Light onErrorContainer vs errorContainer", scheme.onErrorContainer, scheme.errorContainer)
  }

  @Test
  fun metallicFoilStops_preserveInkContrastAndExcludeAntiqueStop() {
    val expectedFoilStops = listOf(GOLD_CHAMPAGNE, GOLD_BRIGHT, GOLD_BASE, GOLD_DEEP)

    listOf(YawmiDarkMetallicPalette, YawmiLightMetallicPalette).forEach { palette ->
      assertEquals(expectedFoilStops, palette.foilStops)
      assertFalse("GOLD_ANTIQUE must not be in foilStops", GOLD_ANTIQUE in palette.foilStops)
      assertEquals(GOLD_INK, palette.inkOnFoil)
      assertTrue(palette.rimStops.isNotEmpty())
      assertTrue(palette.sheenStops.isNotEmpty())

      palette.foilStops.forEachIndexed { index, stop ->
        assertWcagAa(
          label = "inkOnFoil vs foilStops[$index]",
          foreground = palette.inkOnFoil,
          background = stop,
        )
      }
    }
  }

  @Test
  fun semanticStatusColorsAndLegacyAliases_remainDistinctAndConsistent() {
    assertNotEquals(YawmiDarkColorScheme.primary, DarkSuccess)
    assertNotEquals(YawmiDarkColorScheme.primary, DarkOverdue)
    assertNotEquals(YawmiLightColorScheme.primary, LightSuccess)
    assertNotEquals(YawmiLightColorScheme.primary, LightOverdue)

    assertWcagAa("DarkSuccess vs DarkSurface", DarkSuccess, YawmiDarkColorScheme.surface)
    assertWcagAa("DarkOverdue vs DarkSurface", DarkOverdue, YawmiDarkColorScheme.surface)
    assertWcagAa("LightSuccess vs LightSurface", LightSuccess, YawmiLightColorScheme.surface)
    assertWcagAa("LightOverdue vs LightSurface", LightOverdue, YawmiLightColorScheme.surface)

    assertEquals(YawmiDarkColorScheme.primary, DarkAmberPrimary)
    assertEquals(YawmiDarkColorScheme.onPrimary, DarkOnAmber)
    assertEquals(YawmiDarkColorScheme.primaryContainer, DarkAmberContainer)
    assertEquals(YawmiDarkColorScheme.onPrimaryContainer, DarkOnAmberContainer)
    assertEquals(YawmiDarkColorScheme.secondary, DarkSecondarySand)

    assertEquals(YawmiLightColorScheme.primary, LightAmberPrimary)
    assertEquals(YawmiLightColorScheme.onPrimary, LightOnAmber)
    assertEquals(YawmiLightColorScheme.primaryContainer, LightAmberContainer)
    assertEquals(YawmiLightColorScheme.onPrimaryContainer, LightOnAmberContainer)
    assertEquals(YawmiLightColorScheme.secondary, LightSecondaryBronze)
  }

  @Test
  fun yawmiTheme_providesDarkAndLightMetallicPalettesAndSemanticColors() {
    lateinit var darkPalette: YawmiMetallicPalette
    lateinit var darkSemantic: YawmiSemanticColors
    var darkPrimary = Color.Unspecified

    lateinit var lightPalette: YawmiMetallicPalette
    lateinit var lightSemantic: YawmiSemanticColors
    var lightPrimary = Color.Unspecified

    composeTestRule.setContent {
      YawmiTheme(themeMode = AppThemeMode.DARK) {
        darkPalette = LocalYawmiMetallicPalette.current
        darkSemantic = LocalYawmiSemanticColors.current
        darkPrimary = MaterialTheme.colorScheme.primary
      }
      YawmiTheme(themeMode = AppThemeMode.LIGHT) {
        lightPalette = LocalYawmiMetallicPalette.current
        lightSemantic = LocalYawmiSemanticColors.current
        lightPrimary = MaterialTheme.colorScheme.primary
      }
    }
    composeTestRule.waitForIdle()

    assertTrue(darkPalette.isDark)
    assertEquals(YawmiDarkMetallicPalette, darkPalette)
    assertEquals(DarkSuccess, darkSemantic.success)
    assertEquals(DarkOverdue, darkSemantic.overdue)
    assertEquals(GOLD_BASE, darkPrimary)

    assertFalse(lightPalette.isDark)
    assertEquals(YawmiLightMetallicPalette, lightPalette)
    assertEquals(LightSuccess, lightSemantic.success)
    assertEquals(LightOverdue, lightSemantic.overdue)
    assertEquals(LIGHT_GOLD_TEXT, lightPrimary)
  }

  @Test
  fun metallicBrushes_mirrorCleanlyBetweenLtrEnglishAndRtlArabic() {
    lateinit var ltrDirection: LayoutDirection
    lateinit var rtlDirection: LayoutDirection
    lateinit var ltrFoil: Brush
    lateinit var rtlFoil: Brush
    lateinit var ltrHorizontal: Brush
    lateinit var rtlHorizontal: Brush
    lateinit var ltrRim: Brush
    lateinit var rtlRim: Brush
    lateinit var ltrSheen: Brush
    lateinit var rtlSheen: Brush

    composeTestRule.setContent {
      YawmiTheme(themeMode = AppThemeMode.DARK) {
        ProvideYawmiLocale(language = AppLanguage.ENGLISH) {
          ltrDirection = LocalLayoutDirection.current
          ltrFoil = rememberMetallicFoilBrush()
          ltrHorizontal = rememberMetallicHorizontalFoilBrush()
          ltrRim = rememberMetallicRimBrush()
          ltrSheen = rememberMetallicSheenBrush()
        }
        ProvideYawmiLocale(language = AppLanguage.ARABIC) {
          rtlDirection = LocalLayoutDirection.current
          rtlFoil = rememberMetallicFoilBrush()
          rtlHorizontal = rememberMetallicHorizontalFoilBrush()
          rtlRim = rememberMetallicRimBrush()
          rtlSheen = rememberMetallicSheenBrush()
        }
      }
    }
    composeTestRule.waitForIdle()

    assertEquals(LayoutDirection.Ltr, ltrDirection)
    assertEquals(LayoutDirection.Rtl, rtlDirection)
    assertNotEquals(ltrFoil, rtlFoil)
    assertNotEquals(ltrHorizontal, rtlHorizontal)
    assertNotEquals(ltrRim, rtlRim)
    assertNotEquals(ltrSheen, rtlSheen)
  }
}
