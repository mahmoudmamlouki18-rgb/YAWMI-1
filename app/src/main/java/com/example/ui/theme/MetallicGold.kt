package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

@Immutable
data class YawmiMetallicPalette(
  val isDark: Boolean,
  val foilStops: List<Color>,
  val inkOnFoil: Color,
  val rimStops: List<Color>,
  val sheenStops: List<Color>,
  val hairlineGold: Color,
  val foilBrush: Brush,
  val horizontalFoilBrush: Brush,
  val rimBrush: Brush,
  val sheenBrush: Brush,
) {
  fun foilBrush(layoutDirection: LayoutDirection): Brush =
    directionalLinearBrush(colors = foilStops, layoutDirection = layoutDirection)

  fun horizontalFoilBrush(layoutDirection: LayoutDirection): Brush =
    directionalHorizontalBrush(colors = foilStops, layoutDirection = layoutDirection)

  fun rimBrush(layoutDirection: LayoutDirection): Brush =
    directionalLinearBrush(colors = rimStops, layoutDirection = layoutDirection)

  fun sheenBrush(layoutDirection: LayoutDirection): Brush =
    directionalLinearBrush(colors = sheenStops, layoutDirection = layoutDirection)
}

internal val YawmiMetallicFoilStops: List<Color> =
  listOf(
    GOLD_CHAMPAGNE,
    GOLD_BRIGHT,
    GOLD_BASE,
    GOLD_DEEP,
  )

internal val YawmiDarkRimStops: List<Color> =
  listOf(
    GOLD_CHAMPAGNE.copy(alpha = 0.72f),
    GOLD_BASE.copy(alpha = 0.42f),
    GOLD_DEEP.copy(alpha = 0.60f),
  )

internal val YawmiLightRimStops: List<Color> =
  listOf(
    GOLD_BRIGHT.copy(alpha = 0.60f),
    GOLD_BASE.copy(alpha = 0.45f),
    GOLD_ANTIQUE.copy(alpha = 0.55f),
  )

internal val YawmiDarkSheenStops: List<Color> =
  listOf(
    GOLD_CHAMPAGNE.copy(alpha = 0.10f),
    GOLD_BASE.copy(alpha = 0.04f),
    Color.Transparent,
    GOLD_DEEP.copy(alpha = 0.08f),
  )

internal val YawmiLightSheenStops: List<Color> =
  listOf(
    Color.White.copy(alpha = 0.65f),
    GOLD_CHAMPAGNE.copy(alpha = 0.18f),
    Color.Transparent,
    GOLD_BASE.copy(alpha = 0.08f),
  )

val YawmiDarkMetallicPalette =
  YawmiMetallicPalette(
    isDark = true,
    foilStops = YawmiMetallicFoilStops,
    inkOnFoil = GOLD_INK,
    rimStops = YawmiDarkRimStops,
    sheenStops = YawmiDarkSheenStops,
    hairlineGold = DarkBorderGoldSubtle,
    foilBrush = directionalLinearBrush(YawmiMetallicFoilStops, LayoutDirection.Ltr),
    horizontalFoilBrush = directionalHorizontalBrush(YawmiMetallicFoilStops, LayoutDirection.Ltr),
    rimBrush = directionalLinearBrush(YawmiDarkRimStops, LayoutDirection.Ltr),
    sheenBrush = directionalLinearBrush(YawmiDarkSheenStops, LayoutDirection.Ltr),
  )

val YawmiLightMetallicPalette =
  YawmiMetallicPalette(
    isDark = false,
    foilStops = YawmiMetallicFoilStops,
    inkOnFoil = GOLD_INK,
    rimStops = YawmiLightRimStops,
    sheenStops = YawmiLightSheenStops,
    hairlineGold = LightBorderGoldSubtle,
    foilBrush = directionalLinearBrush(YawmiMetallicFoilStops, LayoutDirection.Ltr),
    horizontalFoilBrush = directionalHorizontalBrush(YawmiMetallicFoilStops, LayoutDirection.Ltr),
    rimBrush = directionalLinearBrush(YawmiLightRimStops, LayoutDirection.Ltr),
    sheenBrush = directionalLinearBrush(YawmiLightSheenStops, LayoutDirection.Ltr),
  )

val LocalYawmiMetallicPalette = staticCompositionLocalOf { YawmiDarkMetallicPalette }

@Composable
fun rememberMetallicFoilBrush(): Brush {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  return palette.foilBrush(layoutDirection)
}

@Composable
fun rememberMetallicHorizontalFoilBrush(): Brush {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  return palette.horizontalFoilBrush(layoutDirection)
}

@Composable
fun rememberMetallicRimBrush(): Brush {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  return palette.rimBrush(layoutDirection)
}

@Composable
fun rememberMetallicSheenBrush(): Brush {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  return palette.sheenBrush(layoutDirection)
}

private fun directionalLinearBrush(
  colors: List<Color>,
  layoutDirection: LayoutDirection,
): Brush =
  when (layoutDirection) {
    LayoutDirection.Ltr ->
      Brush.linearGradient(
        colors = colors,
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
      )
    LayoutDirection.Rtl ->
      Brush.linearGradient(
        colors = colors,
        start = Offset(Float.POSITIVE_INFINITY, 0f),
        end = Offset(0f, Float.POSITIVE_INFINITY),
      )
  }

private fun directionalHorizontalBrush(
  colors: List<Color>,
  layoutDirection: LayoutDirection,
): Brush =
  when (layoutDirection) {
    LayoutDirection.Ltr ->
      Brush.linearGradient(
        colors = colors,
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, 0f),
      )
    LayoutDirection.Rtl ->
      Brush.linearGradient(
        colors = colors,
        start = Offset(Float.POSITIVE_INFINITY, 0f),
        end = Offset(0f, 0f),
      )
  }
