package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GOLD_ANTIQUE
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.LocalYawmiMetallicPalette

internal object YawmiMetallicButtonTokens {
  val PressedFoilStops: List<Color> =
    listOf(
      GOLD_BRIGHT,
      GOLD_BASE,
      GOLD_BASE,
      GOLD_DEEP,
    )
}

/**
 * Primary polished Metallic Gold CTA button with multi-stop directional foil gradient,
 * calculated top specular reflection, metallic rim edge, dark-bronze bevel depth,
 * Dark/Light palette support, RTL/LTR gradient mirroring, and WCAG AA contrast.
 */
@Composable
fun YawmiMetallicButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = MaterialTheme.shapes.medium,
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  content: @Composable RowScope.() -> Unit,
) {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  val isPressed by interactionSource.collectIsPressedAsState()

  val foilBrush =
    remember(palette, layoutDirection, isPressed) {
      if (isPressed) {
        directionalLinearBrush(
          colors = YawmiMetallicButtonTokens.PressedFoilStops,
          layoutDirection = layoutDirection,
        )
      } else {
        palette.foilBrush(layoutDirection)
      }
    }
  val rimBrush = remember(palette, layoutDirection) { palette.rimBrush(layoutDirection) }

  val disabledBackground = MaterialTheme.colorScheme.surfaceContainerHigh
  val disabledBorder = MaterialTheme.colorScheme.outlineVariant
  val contentColor =
    if (enabled) palette.inkOnFoil else MaterialTheme.colorScheme.onSurfaceVariant

  val elevation =
    when {
      !enabled -> 0.dp
      isPressed -> 1.dp
      palette.isDark -> 4.dp
      else -> 3.dp
    }

  val topHighlightAlpha = if (isPressed) 0.14f else 0.28f
  val bronzeBevelAlpha = if (palette.isDark) 0.42f else 0.34f

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .defaultMinSize(minWidth = ButtonDefaults.MinWidth, minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .shadow(elevation = elevation, shape = shape, clip = false)
        .clip(shape)
        .drawWithCache {
          val outline = shape.createOutline(size, layoutDirection, this)
          val topSpecularBrush =
            Brush.verticalGradient(
              colors = listOf(Color.White.copy(alpha = topHighlightAlpha), Color.Transparent),
              startY = 0f,
              endY = (size.height * 0.46f).coerceAtLeast(1f),
            )
          val bottomBronzeBevelBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  GOLD_ANTIQUE.copy(alpha = bronzeBevelAlpha),
                ),
              startY = (size.height * 0.72f).coerceAtLeast(0f),
              endY = size.height.coerceAtLeast(1f),
            )
          val borderStroke = Stroke(width = (if (palette.isDark) 1.dp else 1.25.dp).toPx())
          val disabledStroke = Stroke(width = 1.dp.toPx())
          onDrawBehind {
            if (enabled) {
              drawOutline(outline = outline, brush = foilBrush)
              drawOutline(outline = outline, brush = topSpecularBrush)
              drawOutline(outline = outline, brush = bottomBronzeBevelBrush, style = borderStroke)
              drawOutline(outline = outline, brush = rimBrush, style = borderStroke)
            } else {
              drawOutline(outline = outline, color = disabledBackground)
              drawOutline(outline = outline, color = disabledBorder, style = disabledStroke)
            }
          }
        }
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = contentColor),
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        )
        .padding(contentPadding),
  ) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
      ProvideTextStyle(value = MaterialTheme.typography.labelLarge) {
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          content = content,
        )
      }
    }
  }
}

/**
 * Secondary Metallic Gold outlined button featuring a calm theme-consistent surface and a
 * multi-stop directional metallic rim border ([LocalYawmiMetallicPalette.rimBrush]).
 */
@Composable
fun YawmiMetallicOutlinedButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = MaterialTheme.shapes.medium,
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  content: @Composable RowScope.() -> Unit,
) {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  val isPressed by interactionSource.collectIsPressedAsState()

  val rimBrush = remember(palette, layoutDirection) { palette.rimBrush(layoutDirection) }
  val baseSurface = MaterialTheme.colorScheme.surface
  val pressedOverlay =
    remember(palette) {
      if (palette.isDark) GOLD_BASE.copy(alpha = 0.12f)
      else GOLD_BASE.copy(alpha = 0.10f)
    }
  val disabledSurface = MaterialTheme.colorScheme.surfaceContainerLow
  val disabledBorder = MaterialTheme.colorScheme.outlineVariant
  val contentColor =
    if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .defaultMinSize(minWidth = ButtonDefaults.MinWidth, minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .clip(shape)
        .drawWithCache {
          val outline = shape.createOutline(size, layoutDirection, this)
          val rimStroke = Stroke(width = 1.25.dp.toPx())
          val disabledStroke = Stroke(width = 1.dp.toPx())
          val subtleEdgeSheen =
            Brush.verticalGradient(
              colors =
                listOf(
                  (if (palette.isDark) Color.White else GOLD_BRIGHT).copy(
                    alpha = if (palette.isDark) 0.08f else 0.14f
                  ),
                  Color.Transparent,
                ),
              startY = 0f,
              endY = 3.dp.toPx(),
            )
          onDrawBehind {
            if (enabled) {
              drawOutline(outline = outline, color = baseSurface)
              if (isPressed) {
                drawOutline(outline = outline, color = pressedOverlay)
              }
              drawOutline(outline = outline, brush = subtleEdgeSheen, style = rimStroke)
              drawOutline(outline = outline, brush = rimBrush, style = rimStroke)
            } else {
              drawOutline(outline = outline, color = disabledSurface)
              drawOutline(outline = outline, color = disabledBorder, style = disabledStroke)
            }
          }
        }
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = contentColor),
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        )
        .padding(contentPadding),
  ) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
      ProvideTextStyle(value = MaterialTheme.typography.labelLarge) {
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          content = content,
        )
      }
    }
  }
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
