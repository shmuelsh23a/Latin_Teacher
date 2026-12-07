package org.latinteacher.app.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList

/**
 * The language of the course's Latin. Text that carries it is announced as Latin to whatever reads the screen
 * aloud or sends it to a braille display, which can then choose a Latin voice or table if it has one.
 */
val Latin = LocaleList("la")

/** Latin words standing by themselves: the same letters, marked with their language. */
fun latin(text: String): AnnotatedString = AnnotatedString(text, SpanStyle(localeList = Latin))

/**
 * Turns the light markup of the course texts into styled text: *Latin* in italics, **terms** in bold.
 * What is in italics is also marked as Latin ([Latin]).
 */
fun markup(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    var bold = false
    var italic = false
    val run = StringBuilder()

    fun flush() {
        if (run.isEmpty()) return
        val style = SpanStyle(
            fontWeight = if (bold) FontWeight.Bold else null,
            fontStyle = if (italic) FontStyle.Italic else null,
            localeList = if (italic) Latin else null,
        )
        pushStyle(style)
        append(run.toString())
        pop()
        run.clear()
    }

    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                flush()
                bold = !bold
                i += 2
            }
            text[i] == '*' -> {
                flush()
                italic = !italic
                i++
            }
            else -> {
                run.append(text[i])
                i++
            }
        }
    }
    flush()
}

/** The markup removed: for places that show plain text. */
fun plainText(text: String): String = text.replace("*", "")
