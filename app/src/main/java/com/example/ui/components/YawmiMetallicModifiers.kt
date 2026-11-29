package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_INK
import com.example.ui.theme.LocalYawmiMetallicPalette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Applies a multi-stop Metallic Gold border using the active theme's [LocalYawmiMetallicPalette],
 * mirroring gradient direction for RTL/LTR while preserving the caller's [shape] and dimensions.
 */
fun Modifier.metallicRimBorder(
  shape: Shape,
  width: Dp = 1.dp,
  enabled: Boolean = true,
): Modifier =
  if (!enabled || width <= 0.dp) {
    this
  } else {
    composed {
      val palette = LocalYawmiMetallicPalette.current
      val layoutDirection = LocalLayoutDirection.current
      val brush = remember(palette, layoutDirection) { palette.rimBrush(layoutDirection) }
      this.border(width = width, brush = brush, shape = shape)
    }
  }

/**
 * Draws a subtle, non-animated metallic reflection behind elevated surface content using
 * [drawWithCache] and [remember] so no allocations occur per frame and text contrast stays intact.
 */
fun Modifier.metallicSheenBackground(
  shape: Shape = RectangleShape,
  baseColor: Color = Color.Unspecified,
  intensity: Float = 1f,
): Modifier = composed {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  val resolvedBaseColor =
    if (baseColor == Color.Unspecified) MaterialTheme.colorScheme.surface else baseColor
  val clampedIntensity = intensity.coerceIn(0f, 1.5f)
  val sheenBrush =
    remember(palette, layoutDirection, clampedIntensity) {
      if (clampedIntensity == 1f) {
        palette.sheenBrush(layoutDirection)
      } else {
        directionalSheenBrush(
          colors =
            palette.sheenStops.map { stop ->
              stop.copy(alpha = (stop.alpha * clampedIntensity).coerceIn(0f, 1f))
            },
          layoutDirection = layoutDirection,
        )
      }
    }
  val specularStops =
    remember(palette, clampedIntensity) {
      val highlightColor = if (palette.isDark) GOLD_CHAMPAGNE else Color.White
      val peakAlpha = (if (palette.isDark) 0.06f else 0.24f) * clampedIntensity
      listOf(
        highlightColor.copy(alpha = peakAlpha.coerceIn(0f, 1f)),
        Color.Transparent,
      )
    }

  this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val specularBrush =
      Brush.verticalGradient(
        colors = specularStops,
        startY = 0f,
        endY = (size.height * 0.35f).coerceAtLeast(1f),
      )
    onDrawBehind {
      if (resolvedBaseColor != Color.Transparent) {
        drawOutline(outline = outline, color = resolvedBaseColor)
      }
      if (clampedIntensity > 0f) {
        drawOutline(outline = outline, brush = sheenBrush)
        drawOutline(outline = outline, brush = specularBrush)
      }
    }
  }
}

/**
 * Selects the higher-contrast foreground ink ([darkInk] vs [lightInk]) over [background]
 * using exact WCAG 2.1 relative luminance and contrast ratio calculations.
 */
fun accessibleInkOn(
  background: Color,
  darkInk: Color = GOLD_INK,
  lightInk: Color = Color.White,
): Color {
  val darkContrast = wcagContrastRatio(darkInk, background)
  val lightContrast = wcagContrastRatio(lightInk, background)
  return if (darkContrast >= lightContrast) darkInk else lightInk
}

fun wcagRelativeLuminance(color: Color): Double {
  val srgb = if (color.colorSpace == ColorSpaces.Srgb) color else color.convert(ColorSpaces.Srgb)
  val r = linearizeSrgbChannel(srgb.red)
  val g = linearizeSrgbChannel(srgb.green)
  val b = linearizeSrgbChannel(srgb.blue)
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

fun wcagContrastRatio(foreground: Color, background: Color): Double {
  val l1 = wcagRelativeLuminance(foreground)
  val l2 = wcagRelativeLuminance(background)
  val lighter = max(l1, l2)
  val darker = min(l1, l2)
  return (lighter + 0.05) / (darker + 0.05)
}

private fun linearizeSrgbChannel(channel: Float): Double {
  val c = channel.toDouble().coerceIn(0.0, 1.0)
  return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}

private fun directionalSheenBrush(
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
