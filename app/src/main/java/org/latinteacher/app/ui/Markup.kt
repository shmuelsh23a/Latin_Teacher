package org.latinteacher.app.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

/** Turns the light markup of the course texts into styled text: *Latin* in italics, **terms** in bold. */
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
