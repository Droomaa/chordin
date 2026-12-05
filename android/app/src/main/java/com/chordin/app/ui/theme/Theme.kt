package com.chordin.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Tema ChordIn tanpa dynamic color: identitas violet DESIGN.md tidak boleh diganti wallpaper.
 * [darkTheme] diisi MainActivity dari ThemeRepository (pilihan Profile, PRD F6); bawaannya mengikuti sistem.
 */
@Composable
fun ChordInTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = AppColors.Purple,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.ink,
            onSurface = palette.ink,
        )
    } else {
        lightColorScheme(
            primary = AppColors.Purple,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.ink,
            onSurface = palette.ink,
        )
    }
    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}
