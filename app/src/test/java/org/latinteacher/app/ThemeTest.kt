package org.latinteacher.app

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import org.latinteacher.app.ui.AnswerColors
import org.latinteacher.app.ui.Dark
import org.latinteacher.app.ui.Light

/** Every pair of colours the app prints text in can be read: a contrast of 4.5 to 1 at least (WCAG 2.2, level AA). */
class ThemeTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun check(name: String, s: ColorScheme, right: Color, rightContainer: Color) {
        val pairs = listOf(
            "text on the background" to (s.onBackground to s.background),
            "text on a card" to (s.onSurface to s.surfaceVariant),
            "small print on the background" to (s.onSurfaceVariant to s.background),
            "small print on a card" to (s.onSurfaceVariant to s.surfaceVariant),
            "an elided syllable" to (s.outline to s.background),
            "a link or a title" to (s.primary to s.background),
            "a link on a card" to (s.primary to s.surfaceVariant),
            "the label of a button" to (s.onPrimary to s.primary),
            "a chosen answer" to (s.onSurface to s.primaryContainer),
            "the streak card" to (s.onSecondaryContainer to s.secondaryContainer),
            "a right answer" to (s.onSurface to rightContainer),
            "the word Correct" to (right to rightContainer),
            "a right mark" to (right to s.background),
            "a wrong answer" to (s.onSurface to s.errorContainer),
            "the explanation of a mistake" to (s.onErrorContainer to s.errorContainer),
            "a wrong mark" to (s.error to s.background),
        )
        for ((what, colours) in pairs) {
            val ratio = contrast(colours.first, colours.second)
            assertTrue("$name: $what has a contrast of $ratio", ratio >= 4.5f)
        }
    }

    @Test
    fun theLightThemeCanBeRead() = check("light", Light, AnswerColors.rightLight, AnswerColors.rightContainerLight)

    @Test
    fun theDarkThemeCanBeRead() = check("dark", Dark, AnswerColors.rightDark, AnswerColors.rightContainerDark)
}
