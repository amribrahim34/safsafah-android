package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = Ink,
    secondary = Accent,
    secondaryContainer = PrimaryLight,
    onSecondaryContainer = Ink,
    background = Background,
    surface = Surface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = Error,
    surfaceVariant = PrimaryLight,
    onSurfaceVariant = TextSecondary,
    outline = Color(0xFFBDBDBD),
    outlineVariant = Divider,
    // Menus, dialogs and drawers read these; left unset they come out Material's lavender.
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = SectionBg
)

/** The design, like the website, is light only. */
@Composable
fun SafsafahTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
