package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.LocalYawmiMetallicPalette

/**
 * Shared Metallic Gold Floating Action Button featuring the calibrated 24k polished metallic gold
 * finish matching DailyProgressCard: opaque 6-stop metallic foil, sculpted sheen ribbon, sharp
 * diagonal reflective streaks, beveled metallic rims, pinpoint glints, and high-contrast ink.
 */
@Composable
fun YawmiMetallicFab(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  contentDescription: String? = null,
  shape: Shape = FloatingActionButtonDefaults.shape,
  interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
  content: @Composable () -> Unit,
) {
  val palette = LocalYawmiMetallicPalette.current
  val layoutDirection = LocalLayoutDirection.current
  val isPressed by interactionSource.collectIsPressedAsState()

  val disabledSurface = MaterialTheme.colorScheme.surfaceContainerHigh
  val disabledBorder = MaterialTheme.colorScheme.outlineVariant
  val iconTint =
    if (enabled) palette.inkOnFoil else MaterialTheme.colorScheme.onSurfaceVariant

  val elevation =
    when {
      !enabled -> 0.dp
      isPressed -> 2.dp
      else -> 6.dp
    }

  val semanticsModifier =
    if (contentDescription != null) {
      Modifier.semantics { this.contentDescription = contentDescription }
    } else {
      Modifier
    }

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .then(semanticsModifier)
        .defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
        .minimumInteractiveComponentSize()
        .shadow(elevation = elevation, shape = shape, clip = false)
        .clip(shape)
        .drawWithCache {
          val width = size.width.coerceAtLeast(1f)
          val height = size.height.coerceAtLeast(1f)
          val isRtl = layoutDirection == LayoutDirection.Rtl
          val startX = if (isRtl) width else 0f
          val endX = if (isRtl) 0f else width
          val outline = shape.createOutline(size, layoutDirection, this)
          val clipShapePath = Path().apply { addOutline(outline) }

          // 1. Fully opaque (alpha = 1.0f) 6-stop 24k metallic gold base (normal vs pressed)
          val foilBaseBrush =
            if (isPressed) {
              Brush.linearGradient(
                0.00f to Color(0xFF7B5412),
                0.18f to Color(0xFF9E6F1A),
                0.42f to GOLD_DEEP,
                0.68f to Color(0xFFC9982C),
                0.88f to Color(0xFFEBC14A),
                1.00f to Color(0xFF7B5412),
                start = Offset(startX, height * 0.92f),
                end = Offset(endX, height * 0.08f),
              )
            } else {
              Brush.linearGradient(
                0.00f to Color(0xFF8B5F14),
                0.15f to GOLD_DEEP,
                0.35f to Color(0xFFC9982C),
                0.56f to Color(0xFFF0C64C),
                0.78f to Color(0xFFF7E292),
                1.00f to Color(0xFF9E6F1A),
                start = Offset(startX, height * 0.92f),
                end = Offset(endX, height * 0.08f),
              )
            }

          // 2. Directional reflection pool (controlled alpha, never washes out the gold base)
          val glowFactor = if (isPressed) 0.55f else 1.0f
          val sweepGlowCenter =
            Offset(if (isRtl) width * 0.24f else width * 0.76f, height * 0.24f)
          val sweepGlowBrush =
            Brush.radialGradient(
              0.00f to Color(0xFFFFF4C8).copy(alpha = (if (palette.isDark) 0.30f else 0.22f) * glowFactor),
              0.45f to Color(0xFFF0C64C).copy(alpha = (if (palette.isDark) 0.18f else 0.12f) * glowFactor),
              1.00f to Color.Transparent,
              center = sweepGlowCenter,
              radius = width * 0.68f,
            )

          // 3. Sculpted curved upper specular sheen ribbon & lower fold crest
          val topRibbonPath =
            Path().apply {
              if (isRtl) {
                moveTo(0f, 0f)
                lineTo(width * 0.80f, 0f)
                cubicTo(width * 0.54f, height * 0.18f, width * 0.36f, height * 0.44f, 0f, height * 0.48f)
                close()
              } else {
                moveTo(width, 0f)
                lineTo(width * 0.20f, 0f)
                cubicTo(width * 0.46f, height * 0.18f, width * 0.64f, height * 0.44f, width, height * 0.48f)
                close()
              }
            }
          val topRibbonBrush =
            Brush.linearGradient(
              0.00f to Color(0xFFFFF4C4).copy(alpha = (if (palette.isDark) 0.24f else 0.18f) * glowFactor),
              0.60f to GOLD_BRIGHT.copy(alpha = 0.10f * glowFactor),
              1.00f to Color.Transparent,
              start = Offset(if (isRtl) width * 0.2f else width * 0.8f, 0f),
              end = Offset(width * 0.5f, height * 0.52f),
            )

          val foldCrestPath =
            Path().apply {
              if (isRtl) {
                moveTo(width * 0.20f, height)
                cubicTo(width * 0.50f, height * 0.72f, width * 0.76f, height * 0.76f, width, height * 0.60f)
                lineTo(width, height)
                close()
              } else {
                moveTo(width * 0.80f, height)
                cubicTo(width * 0.50f, height * 0.72f, width * 0.24f, height * 0.76f, 0f, height * 0.60f)
                lineTo(0f, height)
                close()
              }
            }
          val foldCrestBrush =
            Brush.linearGradient(
              0.00f to Color.Transparent,
              0.50f to Color(0xFFF0C64C).copy(alpha = 0.22f * glowFactor),
              1.00f to Color(0xFFFFF3BE).copy(alpha = 0.30f * glowFactor),
              start = Offset(width * 0.40f, height),
              end = Offset(startX, height * 0.62f),
            )

          // 4. Sharp diagonal reflective streaks + subtle antique-gold relief shadow
          val streakColor = Color(0xFFFFF5CC)
          val streakStart1 = Offset(if (isRtl) width * 0.14f else width * 0.86f, height * 0.26f)
          val streakEnd1 = Offset(if (isRtl) width * 0.58f else width * 0.42f, height * 0.06f)
          val streakBrush1 =
            Brush.linearGradient(
              0.00f to Color.Transparent,
              0.35f to streakColor.copy(alpha = 0.36f * glowFactor),
              0.70f to streakColor.copy(alpha = 0.58f * glowFactor),
              1.00f to Color.Transparent,
              start = streakStart1,
              end = streakEnd1,
            )

          val streakStart2 = Offset(if (isRtl) width * 0.38f else width * 0.62f, height * 0.92f)
          val streakEnd2 = Offset(if (isRtl) width * 0.90f else width * 0.10f, height * 0.44f)
          val streakBrush2 =
            Brush.linearGradient(
              0.00f to Color.Transparent,
              0.42f to streakColor.copy(alpha = 0.20f * glowFactor),
              0.78f to GOLD_CHAMPAGNE.copy(alpha = 0.34f * glowFactor),
              1.00f to Color.Transparent,
              start = streakStart2,
              end = streakEnd2,
            )

          // 5. Opaque multi-layered beveled metallic rims
          val outerDropLipBrush =
            Brush.verticalGradient(
              colors = listOf(Color(0xFF9E6F1A), Color(0xFF63410B)),
              startY = 0f,
              endY = height,
            )
          val primaryRimBrush =
            Brush.linearGradient(
              0.00f to Color(0xFFFFF4C2),
              0.24f to Color(0xFFF0C64C),
              0.52f to Color(0xFF8F6216),
              0.78f to Color(0xFFC9982C),
              1.00f to Color(0xFFF7E292),
              start = Offset(startX, 0f),
              end = Offset(endX, height),
            )
          val innerHighlightBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  Color(0xFFFFF7D4).copy(alpha = (if (palette.isDark) 0.48f else 0.38f) * glowFactor),
                  GOLD_CHAMPAGNE.copy(alpha = 0.12f * glowFactor),
                  Color.Transparent,
                ),
              startY = 0f,
              endY = height * 0.52f,
            )
          val innerShadowBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  Color(0xFF7B5412).copy(alpha = if (palette.isDark) 0.48f else 0.36f),
                ),
              startY = height * 0.56f,
              endY = height,
            )

          val outerLipStroke = Stroke(width = 2.2.dp.toPx())
          val primaryRimStroke = Stroke(width = 1.4.dp.toPx())
          val innerBevelStroke = Stroke(width = 1.8.dp.toPx())
          val disabledStroke = Stroke(width = 1.dp.toPx())

          // 6. Pinpoint specular rim glints (sit cleanly on both CircleShape and RoundedCornerShape)
          val topRimGlintCenter =
            Offset(if (isRtl) width * 0.17f else width * 0.83f, height * 0.17f)
          val bottomRimGlintCenter =
            Offset(if (isRtl) width * 0.83f else width * 0.17f, height * 0.83f)

          onDrawBehind {
            if (enabled) {
              clipPath(clipShapePath) {
                drawRect(brush = foilBaseBrush)
                drawRect(brush = sweepGlowBrush)
                drawPath(path = topRibbonPath, brush = topRibbonBrush)
                drawPath(path = foldCrestPath, brush = foldCrestBrush)
                drawLine(
                  color = Color(0xFF7B5412).copy(alpha = 0.25f),
                  start = streakStart1 + Offset(0f, 1.5.dp.toPx()),
                  end = streakEnd1 + Offset(0f, 1.5.dp.toPx()),
                  strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                  brush = streakBrush1,
                  start = streakStart1,
                  end = streakEnd1,
                  strokeWidth = 1.3.dp.toPx(),
                  cap = StrokeCap.Round,
                )
                drawLine(
                  brush = streakBrush2,
                  start = streakStart2,
                  end = streakEnd2,
                  strokeWidth = 1.dp.toPx(),
                  cap = StrokeCap.Round,
                )
                drawOutline(outline = outline, brush = innerShadowBrush, style = innerBevelStroke)
                drawOutline(outline = outline, brush = innerHighlightBrush, style = innerBevelStroke)
              }

              drawOutline(outline = outline, brush = outerDropLipBrush, style = outerLipStroke)
              drawOutline(outline = outline, brush = primaryRimBrush, style = primaryRimStroke)

              drawFabPinpointGlint(
                center = topRimGlintCenter,
                radius = 10.dp.toPx(),
                coreColor = Color(0xFFFFFDF0),
                intensity = (if (palette.isDark) 0.86f else 0.68f) * glowFactor,
                crossArmPx = 3.8.dp.toPx(),
              )
              drawFabPinpointGlint(
                center = bottomRimGlintCenter,
                radius = 7.5.dp.toPx(),
                coreColor = Color(0xFFFFFDF0),
                intensity = (if (palette.isDark) 0.62f else 0.48f) * glowFactor,
                crossArmPx = 2.6.dp.toPx(),
              )
            } else {
              drawOutline(outline = outline, color = disabledSurface)
              drawOutline(outline = outline, color = disabledBorder, style = disabledStroke)
            }
          }
        }
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = iconTint),
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        ),
  ) {
    CompositionLocalProvider(LocalContentColor provides iconTint) {
      content()
    }
  }
}

private fun DrawScope.drawFabPinpointGlint(
  center: Offset,
  radius: Float,
  coreColor: Color,
  intensity: Float,
  crossArmPx: Float,
) {
  val clamped = intensity.coerceIn(0f, 1f)
  drawCircle(
    brush =
      Brush.radialGradient(
        0.00f to coreColor.copy(alpha = clamped),
        0.24f to GOLD_CHAMPAGNE.copy(alpha = 0.72f * clamped),
        0.58f to GOLD_BRIGHT.copy(alpha = 0.24f * clamped),
        1.00f to Color.Transparent,
        center = center,
        radius = radius,
      ),
    radius = radius,
    center = center,
  )
  if (crossArmPx > 0.5f) {
    val lineStroke = 1.dp.toPx()
    drawLine(
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color.Transparent, coreColor.copy(alpha = 0.85f * clamped), Color.Transparent),
          startX = center.x - crossArmPx,
          endX = center.x + crossArmPx,
        ),
      start = Offset(center.x - crossArmPx, center.y),
      end = Offset(center.x + crossArmPx, center.y),
      strokeWidth = lineStroke,
      cap = StrokeCap.Round,
    )
    drawLine(
      brush =
        Brush.verticalGradient(
          colors = listOf(Color.Transparent, coreColor.copy(alpha = 0.85f * clamped), Color.Transparent),
          startY = center.y - crossArmPx,
          endY = center.y + crossArmPx,
        ),
      start = Offset(center.x, center.y - crossArmPx),
      end = Offset(center.x, center.y + crossArmPx),
      strokeWidth = lineStroke,
      cap = StrokeCap.Round,
    )
  }
}
