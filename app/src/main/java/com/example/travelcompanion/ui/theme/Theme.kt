package com.example.travelcompanion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Navy = Color(0xFF101F47)
val NavyDeep = Color(0xFF070C20)
val SkyBlue = Color(0xFF5CC8FF)
val Amber = Color(0xFFFFD24C)
val Mint = Color(0xFF7DDFA6)
val Coral = Color(0xFFFF8A80)
val Lavender = Color(0xFFB39DFF)
val Surface = Color(0xFF182750)

private val DarkColors = darkColorScheme(
    primary = SkyBlue,
    secondary = Amber,
    tertiary = Mint,
    background = Navy,
    surface = Surface,
    onPrimary = Navy,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColors = lightColorScheme(
    primary = SkyBlue,
    secondary = Amber,
    tertiary = Mint
)

@Composable
fun TravelCompanionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
