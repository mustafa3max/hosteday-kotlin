package com.hosteday.sdk.sample.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun HostedayTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val customColors = if (isDark) HostedayDarkColors else HostedayLightColors

    val materialColorScheme = if (isDark) {
        darkColorScheme(
            primary = customColors.accent,
            secondary = customColors.secondary,
            background = customColors.primary,
            surface = customColors.surface,
            onPrimary = customColors.textAccent,
            onBackground = customColors.textMain,
            onSurface = customColors.textMain,
            outline = customColors.border
        )
    } else {
        lightColorScheme(
            primary = customColors.accent,
            secondary = customColors.secondary,
            background = customColors.primary,
            surface = customColors.surface,
            onPrimary = customColors.textAccent,
            onBackground = customColors.textMain,
            onSurface = customColors.textMain,
            outline = customColors.border
        )
    }

    CompositionLocalProvider(
        LocalHostedayColors provides customColors
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            content = content
        )
    }
}
