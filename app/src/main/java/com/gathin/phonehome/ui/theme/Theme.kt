package com.gathin.phonehome.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.gathin.phonehome.data.model.ThemeMode

@Composable
fun CleanPhoneTheme(mode: ThemeMode, accent: Color? = null, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val background = when {
        mode == ThemeMode.AMOLED -> Color.Black
        dark -> Ink
        else -> LightBackground
    }
    val surface = when {
        mode == ThemeMode.AMOLED -> Color.Black
        dark -> InkSurface
        else -> LightSurface
    }
    val primary = accent ?: Accent
    val scheme = if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            background = background,
            onBackground = OnInk,
            surface = surface,
            onSurface = OnInk,
            surfaceVariant = InkSurfaceHigh,
            onSurfaceVariant = OnInkMuted,
            outline = SepDark
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            background = background,
            onBackground = OnLight,
            surface = surface,
            onSurface = OnLight,
            surfaceVariant = Color(0xFFE5E5EA),
            onSurfaceVariant = OnLightMuted,
            outline = SepLight
        )
    }
    MaterialTheme(colorScheme = scheme, typography = CleanTypography, content = content)
}
