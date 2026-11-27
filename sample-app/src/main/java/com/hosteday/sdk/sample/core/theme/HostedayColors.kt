package com.hosteday.sdk.sample.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class HostedayExtendedColors(
    val primary: Color,
    val secondary: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val border: Color,
    val accent: Color,
    val accentStrong: Color,
    val textAccent: Color,
    val textMain: Color,
    val textMuted: Color,
    val scrollbarThumb: Color,
    val isDark: Boolean
)

val HostedayDarkColors = HostedayExtendedColors(
    primary = Color(0xFF18181B),
    secondary = Color(0xFF27272A),
    surface = Color(0xFF1F1F22),
    surfaceMuted = Color(0xFF303034),
    border = Color(0xFF3F3F46),
    accent = Color(0xFF34D399),
    accentStrong = Color(0xFF10B981),
    textAccent = Color(0xFF18181B),
    textMain = Color(0xFFF4F4F5),
    textMuted = Color(0xFFD4D4D8),
    scrollbarThumb = Color(0xFF52525B),
    isDark = true
)

val HostedayLightColors = HostedayExtendedColors(
    primary = Color(0xFFE7E7E8),
    secondary = Color(0xFFF1F3F6),
    surface = Color(0xFFF4F5F8),
    surfaceMuted = Color(0xFFE8EBF0),
    border = Color(0xFFC6C6C6),
    accent = Color(0xFF0DBD86),
    accentStrong = Color(0xFF059669),
    textAccent = Color(0xFF111827),
    textMain = Color(0xFF171A20),
    textMuted = Color(0xFF596273),
    scrollbarThumb = Color(0xFF94A3B8),
    isDark = false
)

val LocalHostedayColors = staticCompositionLocalOf { HostedayDarkColors }
