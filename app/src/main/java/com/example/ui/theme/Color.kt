package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Real Metallic Gold Tokens
val GOLD_BASE = Color(0xFFD4AF37)
val GOLD_BRIGHT = Color(0xFFFFD700)
val GOLD_DEEP = Color(0xFFAA771C)
val GOLD_CHAMPAGNE = Color(0xFFF7E7A1)
val GOLD_ANTIQUE = Color(0xFF8C6420)
val GOLD_INK = Color(0xFF111111)
val LIGHT_GOLD_TEXT = Color(0xFF87601E)

// Dark Obsidian & Metallic Gold Tokens (Default)
val DarkBackground = Color(0xFF111111)
val DarkSurface = Color(0xFF1C1C1C)
val DarkSurfaceElevated = Color(0xFF262626)
val DarkSurfaceHighest = Color(0xFF303030)
val DarkSurfaceLowest = Color(0xFF0C0C0C)
val DarkBorder = Color(0xFF2E2B24)
val DarkBorderGoldSubtle = Color(0xFF473A1D)

val DarkPrimary = GOLD_BASE
val DarkOnPrimary = GOLD_INK
val DarkPrimaryContainer = Color(0xFF2C2412)
val DarkOnPrimaryContainer = GOLD_CHAMPAGNE
val DarkSecondary = Color(0xFFD4B483)
val DarkOnSecondary = GOLD_INK
val DarkTertiary = GOLD_CHAMPAGNE
val DarkOnTertiary = GOLD_INK
val DarkTertiaryContainer = Color(0xFF3A2F16)
val DarkOnTertiaryContainer = GOLD_CHAMPAGNE

val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFBDBDBD)
val DarkSuccess = Color(0xFF4CAF7D)
val DarkOverdue = Color(0xFFE5735C)
val DarkErrorContainer = Color(0xFF4A1C16)
val DarkOnErrorContainer = Color(0xFFFFDAD2)

// Warm Ivory & Metallic Gold Tokens (Light)
val LightBackground = Color(0xFFF7F4EC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFEEE9DF)
val LightSurfaceHighest = Color(0xFFE4DDD0)
val LightBorder = Color(0xFFDDD6C7)
val LightBorderGoldSubtle = Color(0xFFCBB682)

val LightPrimary = LIGHT_GOLD_TEXT
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFF3E7C9)
val LightOnPrimaryContainer = Color(0xFF27231C)
val LightSecondary = Color(0xFF7D6240)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightTertiary = GOLD_DEEP
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFF8EAC7)
val LightOnTertiaryContainer = Color(0xFF27231C)

val LightTextPrimary = Color(0xFF27231C)
val LightTextSecondary = Color(0xFF635E56)
val LightSuccess = Color(0xFF2E7D52)
val LightOverdue = Color(0xFFC44B37)
val LightErrorContainer = Color(0xFFFCE8E4)
val LightOnErrorContainer = Color(0xFF5F170E)

// Backward-compatible token aliases preserved from Stage 1
val DarkAmberPrimary = DarkPrimary
val DarkOnAmber = DarkOnPrimary
val DarkAmberContainer = DarkPrimaryContainer
val DarkOnAmberContainer = DarkOnPrimaryContainer
val DarkSecondarySand = DarkSecondary

val LightAmberPrimary = LightPrimary
val LightOnAmber = LightOnPrimary
val LightAmberContainer = LightPrimaryContainer
val LightOnAmberContainer = LightOnPrimaryContainer
val LightSecondaryBronze = LightSecondary
