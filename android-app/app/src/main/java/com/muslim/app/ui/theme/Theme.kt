package com.muslim.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme

private val Parchment = Color(0xFFF7F4ED)
private val Paper = Color(0xFFFFFCF6)
private val Ink = Color(0xFF2D332A)
private val Olive = Color(0xFF485440)
private val Gold = Color(0xFF8A6B36)
private val Muted = Color(0xFF696A5F)
private val Border = Color(0xFFE5DFD2)

private val LightColors = lightColorScheme(
    primary = Olive,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E7DC),
    onPrimaryContainer = Ink,
    secondary = Gold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1E6CD),
    onSecondaryContainer = Color(0xFF45371D),
    background = Parchment,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0ECE3),
    onSurfaceVariant = Muted,
    outline = Border,
    error = Color(0xFF9B3932)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFBCC7AA),
    onPrimary = Color(0xFF283124),
    primaryContainer = Color(0xFF3B4736),
    onPrimaryContainer = Color(0xFFE2E9D9),
    secondary = Color(0xFFD8BC83),
    onSecondary = Color(0xFF3B2E18),
    secondaryContainer = Color(0xFF4A3C25),
    onSecondaryContainer = Color(0xFFF0DFB9),
    background = Color(0xFF191D19),
    onBackground = Color(0xFFECE8DF),
    surface = Color(0xFF232722),
    onSurface = Color(0xFFECE8DF),
    surfaceVariant = Color(0xFF30352F),
    onSurfaceVariant = Color(0xFFC1C4B8),
    outline = Color(0xFF4A5047),
    error = Color(0xFFFFB4AB)
)

@Composable
fun MuslimTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
