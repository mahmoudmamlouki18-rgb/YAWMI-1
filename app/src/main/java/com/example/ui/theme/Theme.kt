package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.preferences.AppThemeMode

internal val YawmiDarkColorScheme =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = LightPrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceTint = DarkPrimary,
    inverseSurface = LightSurface,
    inverseOnSurface = LightTextPrimary,
    error = DarkOverdue,
    onError = DarkOnPrimary,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    scrim = Color(0xFF000000),
    surfaceDim = DarkBackground,
    surfaceBright = DarkSurfaceHighest,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceHighest,
    surfaceContainerHighest = DarkSurfaceHighest,
  )

internal val YawmiLightColorScheme =
  lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    inversePrimary = DarkPrimary,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSurfaceElevated,
    onSecondaryContainer = LightTextPrimary,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceTint = LightPrimary,
    inverseSurface = DarkSurface,
    inverseOnSurface = DarkTextPrimary,
    error = LightOverdue,
    onError = LightOnPrimary,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    outline = LightBorder,
    outlineVariant = LightBorder,
    scrim = Color(0xFF000000),
    surfaceDim = LightSurfaceHighest,
    surfaceBright = LightSurface,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceElevated,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = LightSurfaceHighest,
  )

@Immutable
data class YawmiSemanticColors(
  val success: Color,
  val overdue: Color,
  val borderSubtle: Color,
)

val LocalYawmiSemanticColors =
  staticCompositionLocalOf {
    YawmiSemanticColors(
      success = DarkSuccess,
      overdue = DarkOverdue,
      borderSubtle = DarkBorder,
    )
  }

@Composable
fun YawmiTheme(
  themeMode: AppThemeMode = AppThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  val useDarkTheme =
    when (themeMode) {
      AppThemeMode.DARK -> true
      AppThemeMode.LIGHT -> false
      AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

  val colorScheme = if (useDarkTheme) YawmiDarkColorScheme else YawmiLightColorScheme
  val semanticColors =
    if (useDarkTheme) {
      YawmiSemanticColors(
        success = DarkSuccess,
        overdue = DarkOverdue,
        borderSubtle = DarkBorder,
      )
    } else {
      YawmiSemanticColors(
        success = LightSuccess,
        overdue = LightOverdue,
        borderSubtle = LightBorder,
      )
    }
  val metallicPalette = if (useDarkTheme) YawmiDarkMetallicPalette else YawmiLightMetallicPalette

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDarkTheme
      }
    }
  }

  CompositionLocalProvider(
    LocalYawmiSemanticColors provides semanticColors,
    LocalYawmiMetallicPalette provides metallicPalette,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = YawmiTypography,
      shapes = YawmiShapes,
      content = content,
    )
  }
}
