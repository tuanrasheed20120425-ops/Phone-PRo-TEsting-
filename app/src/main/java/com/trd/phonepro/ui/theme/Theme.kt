package com.trd.phonepro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LiquidBlue = Color(0xFF2979FF)
val LiquidPurple = Color(0xFF7C4DFF)
val DeepGlassDark = Color(0xFF0B1021)
val GlassSurfaceDark = Color(0xFF161E38)
val LightGlassBg = Color(0xFFF3F6FF)
val LightGlassSurface = Color(0xFFFFFFFF)

private val DarkGlassScheme = darkColorScheme(
    primary = LiquidBlue,
    secondary = LiquidPurple,
    background = DeepGlassDark,
    surface = GlassSurfaceDark,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF4F6FF),
    onSurface = Color(0xFFF4F6FF)
)

private val LightGlassScheme = lightColorScheme(
    primary = LiquidBlue,
    secondary = LiquidPurple,
    background = LightGlassBg,
    surface = LightGlassSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF101528),
    onSurface = Color(0xFF101528)
)

@Composable
fun PhoneProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkGlassScheme else LightGlassScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
