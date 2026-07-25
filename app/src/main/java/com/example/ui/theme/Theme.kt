package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFFFA233B),
    secondary = Color(0xFFFF2D55),
    tertiary = AppleMusicAccentGold,
    background = Color(0xFF0D0D0E),
    surface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFF2C2C2E),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0x99FFFFFF)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Color(0xFFFA233B),
    secondary = Color(0xFFFF2D55),
    tertiary = AppleMusicAccentGold,
    background = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE5E5EA),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF1C1C1E),
    onSurface = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF8E8E93)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
  accentColorHex: String? = null,
  content: @Composable () -> Unit,
) {
  val defaultPrimary = Color(0xFFFA233B)
  val defaultSecondary = Color(0xFFFF2D55)

  val parsedPrimary = try {
    if (!accentColorHex.isNullOrBlank()) {
      Color(android.graphics.Color.parseColor(accentColorHex))
    } else {
      defaultPrimary
    }
  } catch (e: Exception) {
    defaultPrimary
  }

  val parsedSecondary = if (parsedPrimary == defaultPrimary) defaultSecondary else parsedPrimary

  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme.copy(primary = parsedPrimary, secondary = parsedSecondary)
      else -> LightColorScheme.copy(primary = parsedPrimary, secondary = parsedSecondary)
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
