package org.latinteacher.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val Light = lightColorScheme(
    primary = Color(0xFF8E2F23),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD3),
    onPrimaryContainer = Color(0xFF3B0905),
    secondary = Color(0xFF6B5B2E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4E0A6),
    onSecondaryContainer = Color(0xFF231B00),
    background = Color(0xFFFFF8F3),
    onBackground = Color(0xFF221A17),
    surface = Color(0xFFFFF8F3),
    onSurface = Color(0xFF221A17),
    surfaceVariant = Color(0xFFF3E4DD),
    onSurfaceVariant = Color(0xFF53433E),
    outline = Color(0xFF7A6862),         // dark enough to be read as text on the background (5:1)
    outlineVariant = Color(0xFFD8C2BB),
    // What Material builds dialogs, switches and menus from. Left unnamed they are its own lilac.
    surfaceTint = Color(0xFF8E2F23),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCF1EB),
    surfaceContainer = Color(0xFFF6EBE5),
    surfaceContainerHigh = Color(0xFFF0E5DF),
    surfaceContainerHighest = Color(0xFFEBE0DA),
)

internal val Dark = darkColorScheme(
    primary = Color(0xFFFFB4A6),
    onPrimary = Color(0xFF5A1009),
    primaryContainer = Color(0xFF73241A),
    onPrimaryContainer = Color(0xFFFFDAD3),
    secondary = Color(0xFFD8C58D),
    onSecondary = Color(0xFF3A2F04),
    secondaryContainer = Color(0xFF524519),
    onSecondaryContainer = Color(0xFFF4E0A6),
    background = Color(0xFF1A1210),
    onBackground = Color(0xFFF0DFD9),
    surface = Color(0xFF1A1210),
    onSurface = Color(0xFFF0DFD9),
    surfaceVariant = Color(0xFF53433E),
    onSurfaceVariant = Color(0xFFD8C2BB),
    outline = Color(0xFFA08C86),
    outlineVariant = Color(0xFF53433E),
    surfaceTint = Color(0xFFFFB4A6),
    surfaceContainerLowest = Color(0xFF140C0A),
    surfaceContainerLow = Color(0xFF231A17),
    surfaceContainer = Color(0xFF271E1B),
    surfaceContainerHigh = Color(0xFF322825),
    surfaceContainerHighest = Color(0xFF3D3330),
)

/** Colours for right and wrong answers, which the Material scheme does not name. */
object AnswerColors {
    val rightLight = Color(0xFF2E6B30)
    val rightDark = Color(0xFF9BD59A)
    val rightContainerLight = Color(0xFFD9F2D6)
    val rightContainerDark = Color(0xFF1F4A21)

    @Composable
    fun right(): Color = if (isSystemInDarkTheme()) rightDark else rightLight

    @Composable
    fun rightContainer(): Color = if (isSystemInDarkTheme()) rightContainerDark else rightContainerLight
}

@Composable
fun LatinTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) Dark else Light
    MaterialTheme(colorScheme = scheme) {
        // Text that names no colour takes this one. Left to itself it would be black, in the dark theme too.
        CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
    }
}
