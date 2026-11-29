package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription as semanticContentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GOLD_ANTIQUE
import com.example.ui.theme.GOLD_BASE
import com.example.ui.theme.GOLD_BRIGHT
import com.example.ui.theme.GOLD_CHAMPAGNE
import com.example.ui.theme.GOLD_DEEP
import com.example.ui.theme.LocalYawmiMetallicPalette
import com.example.ui.theme.LocalYawmiSemanticColors
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

internal object YawmiMetallicProgressTokens {
  val ActiveArcStops: List<Color> =
    listOf(
      GOLD_CHAMPAGNE,
      GOLD_BRIGHT,
      GOLD_BASE,
      GOLD_DEEP,
      GOLD_BASE,
    )
}

internal data class ProgressRingDrawSpec(
  val sanitizedProgress: Float,
  val sweepAngleDegrees: Float,
  val drawsActiveArc: Boolean,
  val isFullCircle: Boolean,
  val strokeCap: StrokeCap,
)

internal fun sanitizeProgress(progress: Float): Float {
  if (progress.isNaN()) return 0f
  if (progress == Float.NEGATIVE_INFINITY) return 0f
  if (progress == Float.POSITIVE_INFINITY) return 1f
  return progress.coerceIn(0f, 1f)
}

internal fun computeProgressSweepAngle(progress: Float): Float =
  (sanitizeProgress(progress) * 360f).coerceIn(0f, 360f)

internal fun computeProgressRingDrawSpec(progress: Float): ProgressRingDrawSpec {
  val sanitized = sanitizeProgress(progress)
  val sweep = computeProgressSweepAngle(sanitized)
  val drawsActive = sanitized > 0f
  val isFull = sanitized >= 1f
  val cap = if (isFull) StrokeCap.Butt else StrokeCap.Round
  return ProgressRingDrawSpec(
    sanitizedProgress = sanitized,
    sweepAngleDegrees = sweep,
    drawsActiveArc = drawsActive,
    isFullCircle = isFull,
    strokeCap = cap,
  )
}

internal fun formatProgressPercentage(
  progress: Float,
  locale: Locale,
): String {
  val sanitized = sanitizeProgress(progress)
  val roundedPercent = (sanitized * 100f).roundToInt().coerceIn(0, 100)
  val formatter =
    NumberFormat.getPercentInstance(locale).apply {
      maximumFractionDigits = 0
      roundingMode = RoundingMode.HALF_UP
    }
  return formatter.format(roundedPercent / 100.0)
}

/**
 * Shared YAWMI Metallic Gold circular progress ring with multi-stop metallic arc gradient,
 * controlled specular highlight, dark-bronze rim depth, calm theme-aware track,
 * safe range/NaN/Infinity handling, RTL/LTR support, flexible center content,
 * and WCAG-compliant percentage typography + ProgressBar semantics.
 */
@Composable
fun YawmiMetallicProgressRing(
  progress: Float,
  modifier: Modifier = Modifier,
  size: Dp = 76.dp,
  strokeWidth: Dp = 8.dp,
  showPercentage: Boolean = true,
  label: String? = null,
  trackColor: Color = Color.Unspecified,
  contentDescription: String? = null,
  content: (@Composable () -> Unit)? = null,
) {
  val palette = LocalYawmiMetallicPalette.current
  val semanticColors = LocalYawmiSemanticColors.current
  val layoutDirection = LocalLayoutDirection.current
  val localizedContext = LocalContext.current
  val activeLocale =
    remember(localizedContext) {
      val locales = localizedContext.resources.configuration.locales
      if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }

  val drawSpec = remember(progress) { computeProgressRingDrawSpec(progress) }
  val sanitizedProgress = drawSpec.sanitizedProgress
  val percentageText =
    remember(sanitizedProgress, activeLocale) {
      formatProgressPercentage(sanitizedProgress, activeLocale)
    }
  val resolvedContentDescription =
    remember(contentDescription, label, percentageText) {
      contentDescription
        ?: if (!label.isNullOrBlank()) "$label: $percentageText" else percentageText
    }

  val resolvedTrackColor =
    if (trackColor != Color.Unspecified) {
      trackColor
    } else if (palette.isDark) {
      MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
      MaterialTheme.colorScheme.surfaceContainerHighest
    }
  val trackSeparatorColor = semanticColors.borderSubtle
  val percentageTextColor = MaterialTheme.colorScheme.primary
  val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant
  val customContentInk = MaterialTheme.colorScheme.onSurface

  val percentageFontSize =
    when {
      size < 60.dp -> 11.sp
      size < 84.dp -> 14.sp
      else -> 17.sp
    }

  val innerCenterPadding = (strokeWidth + 4.dp).coerceAtLeast(6.dp)

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(size)
        .semantics(mergeDescendants = true) {
          progressBarRangeInfo = ProgressBarRangeInfo(current = sanitizedProgress, range = 0f..1f)
          semanticContentDescription = resolvedContentDescription
        }
        .drawWithCache {
          val minDim = this.size.minDimension.coerceAtLeast(1f)
          val maxStrokePx = (minDim * 0.35f).coerceAtLeast(2f)
          val resolvedStrokePx = strokeWidth.toPx().coerceIn(2f, maxStrokePx)
          val inset = resolvedStrokePx / 2f
          val arcDiameter = (minDim - resolvedStrokePx).coerceAtLeast(1f)
          val arcTopLeft = Offset((this.size.width - arcDiameter) / 2f, (this.size.height - arcDiameter) / 2f)
          val arcSize = Size(arcDiameter, arcDiameter)

          val trackStroke = Stroke(width = resolvedStrokePx, cap = StrokeCap.Round)
          val trackOutlineStroke = Stroke(width = (resolvedStrokePx + 1.2.dp.toPx()).coerceAtMost(minDim * 0.4f))
          val bronzeBevelStroke =
            Stroke(
              width = (resolvedStrokePx + 1.5.dp.toPx()).coerceAtMost(minDim * 0.42f),
              cap = drawSpec.strokeCap,
            )
          val primaryArcStroke = Stroke(width = resolvedStrokePx, cap = drawSpec.strokeCap)
          val specularStroke =
            Stroke(width = (resolvedStrokePx * 0.34f).coerceAtLeast(1f), cap = drawSpec.strokeCap)

          val directionalMetallicBrush =
            when (layoutDirection) {
              LayoutDirection.Ltr ->
                Brush.linearGradient(
                  colors = YawmiMetallicProgressTokens.ActiveArcStops,
                  start = Offset(arcTopLeft.x, arcTopLeft.y),
                  end = Offset(arcTopLeft.x + arcSize.width, arcTopLeft.y + arcSize.height),
                )
              LayoutDirection.Rtl ->
                Brush.linearGradient(
                  colors = YawmiMetallicProgressTokens.ActiveArcStops,
                  start = Offset(arcTopLeft.x + arcSize.width, arcTopLeft.y),
                  end = Offset(arcTopLeft.x, arcTopLeft.y + arcSize.height),
                )
            }

          val bronzeBevelBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  GOLD_ANTIQUE.copy(alpha = if (palette.isDark) 0.48f else 0.40f),
                  GOLD_ANTIQUE.copy(alpha = if (palette.isDark) 0.72f else 0.56f),
                ),
              startY = arcTopLeft.y,
              endY = arcTopLeft.y + arcSize.height,
            )

          val specularColor = if (palette.isDark) GOLD_CHAMPAGNE else Color.White
          val specularBrush =
            Brush.verticalGradient(
              colors =
                listOf(
                  specularColor.copy(alpha = if (palette.isDark) 0.42f else 0.52f),
                  Color.Transparent,
                ),
              startY = arcTopLeft.y,
              endY = arcTopLeft.y + (arcSize.height * 0.58f).coerceAtLeast(1f),
            )

          // Keep inset variable referenced cleanly via arcTopLeft calculation
          @Suppress("UNUSED_VARIABLE")
          val ignoredInset = inset

          onDrawBehind {
            drawArc(
              color = trackSeparatorColor,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = arcTopLeft,
              size = arcSize,
              style = trackOutlineStroke,
            )
            drawArc(
              color = resolvedTrackColor,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = arcTopLeft,
              size = arcSize,
              style = trackStroke,
            )

            if (drawSpec.drawsActiveArc) {
              drawArc(
                brush = bronzeBevelBrush,
                startAngle = -90f,
                sweepAngle = drawSpec.sweepAngleDegrees,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = bronzeBevelStroke,
              )
              drawArc(
                brush = directionalMetallicBrush,
                startAngle = -90f,
                sweepAngle = drawSpec.sweepAngleDegrees,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = primaryArcStroke,
              )
              drawArc(
                brush = specularBrush,
                startAngle = -90f,
                sweepAngle = drawSpec.sweepAngleDegrees,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = specularStroke,
              )
            }
          }
        },
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.fillMaxSize().padding(innerCenterPadding),
    ) {
      if (content != null) {
        CompositionLocalProvider(LocalContentColor provides customContentInk) {
          content()
        }
      } else if (showPercentage || !label.isNullOrBlank()) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          if (showPercentage) {
            Text(
              text = percentageText,
              color = percentageTextColor,
              style =
                MaterialTheme.typography.titleMedium.copy(
                  fontSize = percentageFontSize,
                  lineHeight = percentageFontSize * 1.15f,
                  fontWeight = FontWeight.Bold,
                ),
              textAlign = TextAlign.Center,
              maxLines = 1,
              softWrap = false,
            )
          }
          if (!label.isNullOrBlank()) {
            Text(
              text = label,
              color = labelTextColor,
              style = MaterialTheme.typography.labelSmall,
              textAlign = TextAlign.Center,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
