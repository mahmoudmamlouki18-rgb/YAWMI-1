package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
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
import com.example.ui.theme.DarkPrimaryContainer
import com.example.ui.theme.GOLD_ANTIQUE
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.LightPrimaryContainer
import com.example.ui.theme.LightTertiaryContainer
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.LocalYawmiSemanticColors

/**
 * Visual hierarchy levels for [YawmiMetallicCard].
 */
enum class YawmiMetallicCardStyle {
  /** Calm default card with clean surface and subtle neutral border. */
  SUBTLE,

  /** Elevated surface with directional metallic sheen and 1dp metallic rim border. */
  ELEVATED_SHEEN,

  /** Highlighted container with multi-stop metallic gradient, specular polish, and bronze bevel. */
  GOLD_ACCENTED,
}

internal object YawmiMetallicCardTokens {
  val DarkGoldAccentedStops: List<Color> =
    listOf(
      Color(0xFF332914),
      DarkPrimaryContainer,
      Color(0xFF221C0E),
      Color(0xFF1A150B),
    )

  val LightGoldAccentedStops: List<Color> =
    listOf(
      Color(0xFFFCF6E6),
      LightTertiaryContainer,
      LightPrimaryContainer,
    )
}

/**
 * Shared YAWMI Metallic Gold card supporting three visual levels ([YawmiMetallicCardStyle]),
 * Dark/Light themes, RTL/LTR gradient mirroring, optional click interaction with M3 ripple,
 * flexible dynamic height, and WCAG AA foreground contrast across every gradient stop.
 */
@Composable
fun YawmiMetallicCard(
  modifier: Modifier = Modifier,
  style: YawmiMetallicCardStyle = YawmiMetallicCardStyle.SUBTLE,
  shape: Shape = MaterialTheme.shapes.large,
  onClick: (() -> Unit)? = null,
  enabled: Boolean = true,
  borderColorOverride: Color? = null,
  contentPadding: PaddingValues = PaddingValues(0.dp),
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  content: @Composable ColumnScope.() -> Unit,
) {
  val palette = LocalYawmiMetallicPalette.current
  val semanticColors = LocalYawmiSemanticColors.current
  val layoutDirection = LocalLayoutDirection.current

  val elevation =
    when (style) {
      YawmiMetallicCardStyle.SUBTLE -> 0.dp
      YawmiMetallicCardStyle.ELEVATED_SHEEN -> if (palette.isDark) 3.dp else 2.dp
      YawmiMetallicCardStyle.GOLD_ACCENTED -> if (palette.isDark) 5.dp else 4.dp
    }

  val contentColor =
    when (style) {
      YawmiMetallicCardStyle.SUBTLE,
      YawmiMetallicCardStyle.ELEVATED_SHEEN -> MaterialTheme.colorScheme.onSurface
      YawmiMetallicCardStyle.GOLD_ACCENTED -> MaterialTheme.colorScheme.onPrimaryContainer
    }

  val calmSurface = MaterialTheme.colorScheme.surface
  val elevatedSurface =
    if (palette.isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface
  val rimBrush = remember(palette, layoutDirection) { palette.rimBrush(layoutDirection) }
  val goldAccentedBrush =
    remember(palette.isDark, layoutDirection) {
      val stops =
        if (palette.isDark) {
          YawmiMetallicCardTokens.DarkGoldAccentedStops
        } else {
          YawmiMetallicCardTokens.LightGoldAccentedStops
        }
      directionalCardBrush(colors = stops, layoutDirection = layoutDirection)
    }

  val baseInteractionModifier =
    if (onClick != null) {
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .minimumInteractiveComponentSize()
    } else {
      modifier
    }

  val surfaceStyledModifier =
    when (style) {
      YawmiMetallicCardStyle.SUBTLE ->
        baseInteractionModifier
          .clip(shape)
          .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val borderColor = borderColorOverride ?: semanticColors.borderSubtle
            val stroke = Stroke(width = 1.dp.toPx())
            onDrawBehind {
              drawOutline(outline = outline, color = calmSurface)
              drawOutline(outline = outline, color = borderColor, style = stroke)
            }
          }

      YawmiMetallicCardStyle.ELEVATED_SHEEN -> {
        val sheened =
          baseInteractionModifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .metallicSheenBackground(
              shape = shape,
              baseColor = elevatedSurface,
              intensity = 1f,
            )
        if (borderColorOverride != null) {
          sheened.drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val stroke = Stroke(width = 1.dp.toPx())
            onDrawBehind {
              drawOutline(outline = outline, color = borderColorOverride, style = stroke)
            }
          }
        } else {
          sheened.metallicRimBorder(shape = shape, width = 1.dp)
        }
      }

      YawmiMetallicCardStyle.GOLD_ACCENTED ->
        baseInteractionModifier
          .shadow(elevation = elevation, shape = shape, clip = false)
          .clip(shape)
          .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val topHighlightColor = if (palette.isDark) GOLD_CHAMPAGNE else Color.White
            val topHighlightAlpha = if (palette.isDark) 0.11f else 0.45f
            val topSpecularBrush =
              Brush.verticalGradient(
                colors = listOf(topHighlightColor.copy(alpha = topHighlightAlpha), Color.Transparent),
                startY = 0f,
                endY = (size.height * 0.34f).coerceAtLeast(1f),
              )
            val bronzeBevelAlpha = if (palette.isDark) 0.68f else 0.52f
            val bronzeBevelBrush =
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, GOLD_ANTIQUE.copy(alpha = bronzeBevelAlpha)),
                startY = (size.height * 0.55f).coerceAtLeast(0f),
                endY = size.height.coerceAtLeast(1f),
              )
            val stroke = Stroke(width = 1.5.dp.toPx())
            onDrawBehind {
              drawOutline(outline = outline, brush = goldAccentedBrush)
              drawOutline(outline = outline, brush = topSpecularBrush)
              if (borderColorOverride != null) {
                drawOutline(outline = outline, color = borderColorOverride, style = stroke)
              } else {
                drawOutline(outline = outline, brush = bronzeBevelBrush, style = stroke)
                drawOutline(outline = outline, brush = rimBrush, style = stroke)
              }
            }
          }
    }

  val clickableModifier =
    if (onClick != null) {
      surfaceStyledModifier.clickable(
        interactionSource = interactionSource,
        indication = ripple(color = contentColor),
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
      )
    } else {
      surfaceStyledModifier
    }

  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Column(
      modifier = clickableModifier.padding(contentPadding),
      content = content,
    )
  }
}

private fun directionalCardBrush(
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
