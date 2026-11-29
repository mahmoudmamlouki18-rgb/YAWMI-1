package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected as semanticSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DarkPrimaryContainer
import com.example.ui.theme.GOLD_ANTIQUE
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.LightPrimaryContainer
import com.example.ui.theme.LightTertiaryContainer
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.LocalYawmiSemanticColors

internal object YawmiMetallicChipTokens {
  val DarkSelectedStops: List<Color> =
    listOf(
      Color(0xFF332914),
      DarkPrimaryContainer,
      Color(0xFF211B0D),
    )

  val LightSelectedStops: List<Color> =
    listOf(
      Color(0xFFFCF6E6),
      LightTertiaryContainer,
      LightPrimaryContainer,
    )
}

/**
 * Shared Metallic Gold selection/filter chip with calm unselected appearance,
 * multi-stop metallic rim & subtle gold reflection when selected, >= 48.dp touch target,
 * Dark/Light palette support, RTL/LTR layout & gradient mirroring, and WCAG AA contrast.
 */
@Composable
fun YawmiMetallicFilterChip(
  selected: Boolean,
  onSelectedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
  showSelectedIndicator: Boolean = true,
  shape: Shape = MaterialTheme.shapes.small,
  contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  label: @Composable () -> Unit,
) {
  val palette = LocalYawmiMetallicPalette.current
  val semanticColors = LocalYawmiSemanticColors.current
  val layoutDirection = LocalLayoutDirection.current
  val isPressed by interactionSource.collectIsPressedAsState()

  val rimBrush = remember(palette, layoutDirection) { palette.rimBrush(layoutDirection) }
  val selectedBrush =
    remember(palette.isDark, layoutDirection) {
      val stops =
        if (palette.isDark) {
          YawmiMetallicChipTokens.DarkSelectedStops
        } else {
          YawmiMetallicChipTokens.LightSelectedStops
        }
      directionalChipBrush(colors = stops, layoutDirection = layoutDirection)
    }

  val unselectedSurface = MaterialTheme.colorScheme.surface
  val unselectedBorder = semanticColors.borderSubtle
  val disabledSurface =
    if (selected) {
      MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    }
  val disabledBorder = MaterialTheme.colorScheme.outlineVariant
  val pressedOverlay =
    remember(palette.isDark) {
      GOLD_BASE.copy(alpha = if (palette.isDark) 0.10f else 0.08f)
    }

  val contentColor =
    when {
      !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
      selected -> MaterialTheme.colorScheme.onPrimaryContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
    modifier =
      modifier
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .minimumInteractiveComponentSize()
        .clip(shape)
        .drawWithCache {
          val outline = shape.createOutline(size, layoutDirection, this)
          val selectedStroke = Stroke(width = 1.25.dp.toPx())
          val standardStroke = Stroke(width = 1.dp.toPx())
          val specularColor = if (palette.isDark) GOLD_CHAMPAGNE else Color.White
          val specularBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  specularColor.copy(alpha = if (palette.isDark) 0.10f else 0.40f),
                  Color.Transparent,
                ),
              startY = 0f,
              endY = (size.height * 0.40f).coerceAtLeast(1f),
            )
          val bronzeBevelBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  GOLD_ANTIQUE.copy(alpha = if (palette.isDark) 0.42f else 0.34f),
                ),
              startY = (size.height * 0.65f).coerceAtLeast(0f),
              endY = size.height.coerceAtLeast(1f),
            )

          onDrawBehind {
            when {
              !enabled -> {
                drawOutline(outline = outline, color = disabledSurface)
                drawOutline(outline = outline, color = disabledBorder, style = standardStroke)
              }

              selected -> {
                drawOutline(outline = outline, brush = selectedBrush)
                drawOutline(outline = outline, brush = specularBrush)
                if (isPressed) {
                  drawOutline(outline = outline, color = pressedOverlay)
                }
                drawOutline(outline = outline, brush = bronzeBevelBrush, style = selectedStroke)
                drawOutline(outline = outline, brush = rimBrush, style = selectedStroke)
              }

              else -> {
                drawOutline(outline = outline, color = unselectedSurface)
                if (isPressed) {
                  drawOutline(outline = outline, color = pressedOverlay)
                }
                drawOutline(outline = outline, color = unselectedBorder, style = standardStroke)
              }
            }
          }
        }
        .semantics { semanticSelected = selected }
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = contentColor),
          enabled = enabled,
          role = Role.Checkbox,
          onClick = { onSelectedChange(!selected) },
        )
        .padding(contentPadding),
  ) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
      ProvideTextStyle(value = MaterialTheme.typography.labelLarge) {
        if (leadingIcon != null) {
          leadingIcon()
          Spacer(modifier = Modifier.width(6.dp))
        } else if (selected && showSelectedIndicator) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
        }
        label()
      }
    }
  }
}

private fun directionalChipBrush(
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
