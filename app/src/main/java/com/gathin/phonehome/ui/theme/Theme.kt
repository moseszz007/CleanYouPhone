package com.gathin.phonehome.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.gathin.phonehome.data.model.ThemeMode

@Composable
fun CleanPhoneTheme(
    mode: ThemeMode,
    accent: Color? = null,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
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
    // Accent priority: explicit (seasonal) accent -> Material You dynamic primary (Android 12+, opt-out in settings)
    // -> the launcher brand accent.
    val context = LocalContext.current
    val dynamicPrimary = if (accent == null && dynamicColor && Build.VERSION.SDK_INT >= 31) {
        runCatching {
            if (dark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
        }.getOrNull()
    } else {
        null
    }
    val primary = accent ?: dynamicPrimary ?: if (dark) Accent else AccentLight
    val amoled = mode == ThemeMode.AMOLED
    val onPrimaryColor = if (primary.luminance() > 0.5f) Color.Black else Color.White
    val scheme = if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimaryColor,
            primaryContainer = primary.copy(alpha = 0.28f),
            onPrimaryContainer = OnInk,
            secondary = primary,
            onSecondary = onPrimaryColor,
            secondaryContainer = if (amoled) Color(0xFF121214) else InkSurfaceHigh,
            onSecondaryContainer = OnInk,
            background = background,
            onBackground = OnInk,
            surface = surface,
            onSurface = OnInk,
            surfaceVariant = if (amoled) Color(0xFF121214) else InkSurfaceHigh,
            onSurfaceVariant = OnInkMuted,
            surfaceContainerLowest = if (amoled) Color.Black else Ink,
            surfaceContainerLow = if (amoled) Color.Black else Color(0xFF141519),
            surfaceContainer = if (amoled) Color.Black else InkSurface,
            surfaceContainerHigh = if (amoled) Color(0xFF0A0A0C) else Color(0xFF232326),
            surfaceContainerHighest = if (amoled) Color(0xFF121214) else InkSurfaceHigh,
            outline = OutlineDark,
            outlineVariant = SepDark,
            error = Color(0xFFFF8A80),
            onError = Color.Black,
            errorContainer = Color(0xFF5C1A16),
            onErrorContainer = Color(0xFFFFDAD6),
            scrim = Color.Black
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimaryColor,
            primaryContainer = primary.copy(alpha = 0.16f),
            onPrimaryContainer = OnLight,
            secondary = primary,
            onSecondary = onPrimaryColor,
            secondaryContainer = Color(0xFFE5E5EA),
            onSecondaryContainer = OnLight,
            background = background,
            onBackground = OnLight,
            surface = surface,
            onSurface = OnLight,
            surfaceVariant = Color(0xFFE5E5EA),
            onSurfaceVariant = OnLightMuted,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF7F7FA),
            surfaceContainer = LightBackground,
            surfaceContainerHigh = Color(0xFFECECF1),
            surfaceContainerHighest = Color(0xFFE5E5EA),
            outline = OutlineLight,
            outlineVariant = SepLight,
            error = Color(0xFFB3261E),
            onError = Color.White,
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),
            scrim = Color.Black
        )
    }
    MaterialTheme(colorScheme = scheme, typography = CleanTypography, content = content)
}
