package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val GlassColorScheme = darkColorScheme(
    primary = LiquidGlassPrimary,
    secondary = LiquidGlassSecondary,
    background = LiquidGlassBackground,
    surface = LiquidGlassSurface
)

private val NeonColorScheme = darkColorScheme(
    primary = LiquidNeonPrimary,
    secondary = LiquidNeonSecondary,
    background = LiquidNeonBackground,
    surface = LiquidNeonSurface
)

private val EmeraldColorScheme = darkColorScheme(
    primary = LiquidEmeraldPrimary,
    secondary = LiquidEmeraldSecondary,
    background = LiquidEmeraldBackground,
    surface = LiquidEmeraldSurface
)

private val SunsetColorScheme = darkColorScheme(
    primary = LiquidSunsetPrimary,
    secondary = LiquidSunsetSecondary,
    background = LiquidSunsetBackground,
    surface = LiquidSunsetSurface
)

private val SleekColorScheme = lightColorScheme(
    primary = SleekLiquidPrimary,
    secondary = SleekLiquidSecondary,
    background = SleekLiquidBackground,
    surface = SleekLiquidSurface
)

@Composable
fun MyApplicationTheme(
    themeName: String = "Liquid Glass",
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeName) {
        "Liquid Neon" -> NeonColorScheme
        "Liquid Emerald" -> EmeraldColorScheme
        "Liquid Sunset" -> SunsetColorScheme
        "Sleek Interface" -> SleekColorScheme
        else -> GlassColorScheme
    }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
