package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AppleMusicRed: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

val AppleMusicPink: Color
    @Composable
    get() = MaterialTheme.colorScheme.secondary

val AppleMusicDarkBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.background

val AppleMusicDarkSurface: Color
    @Composable
    get() = MaterialTheme.colorScheme.surface

val AppleMusicGlassBorder: Color
    @Composable
    get() = if (MaterialTheme.colorScheme.background == Color(0xFF0D0D0E)) Color(0x33FFFFFF) else Color(0x1F000000)

val AppleMusicCardBg: Color
    @Composable
    get() = MaterialTheme.colorScheme.surfaceVariant

val AppleMusicTextPrimary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onBackground

val AppleMusicTextSecondary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val AppleMusicAccentGold = Color(0xFFFFD60A)
