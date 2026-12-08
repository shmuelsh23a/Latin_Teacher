package org.latinteacher.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Typography
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.latinteacher.app.content.ContentStore
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.ui.AnswerState
import org.latinteacher.app.ui.LatinTheme
import org.latinteacher.app.ui.PairsView
import org.latinteacher.app.ui.joinsMark
import org.latinteacher.app.ui.latin
import org.latinteacher.app.ui.markPlaceIn
import org.latinteacher.app.ui.markup
import org.latinteacher.app.ui.withMarkPlace
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The tick or the cross of an answer is part of the answer's text. It must never cost the answer a letter:
 * where there is no room for it, it goes to the next line, with the last word or alone, and no word is cut
 * that stood whole without it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-480dpi")
class AnswerMarkTest {
    /** The narrowest screen with the largest text, for the test that draws the board. The others measure. */
    @get:Rule(order = 0)
    val textSize = TestRule { base, _ ->
        object : Statement() {
            override fun evaluate() {
                RuntimeEnvironment.setFontScale(1.5f)
                base.evaluate()
            }
        }
    }

    @get:Rule(order = 1)
    val rule = createComposeRule()

    // the text of an answer's button: the app sets no typography of its own
    private val style = Typography().bodyLarge

    /** A measurer for a screen of three pixels to the dp, with the text at [scale]. */
    private fun measurer(scale: Float) = TextMeasurer(
        createFontFamilyResolver(RuntimeEnvironment.getApplication()), Density(3f, scale), LayoutDirection.Ltr,
    )

    private fun TextLayoutResult.lines(text: AnnotatedString) =
        (0 until lineCount).map { text.text.substring(getLineStart(it), getLineEnd(it)).trim() }

    /**
     * The answer as [joinsMark] and [withMarkPlace] have it with [width] pixels for the text: the lines, the
     * mark as "#". This is the choice the button makes, made here again; that the button shows what it chose
     * is the business of [theBoardShowsTheAnswerThatWasChosen].
     */
    private fun shown(measurer: TextMeasurer, answer: AnnotatedString, width: Int): List<String> {
        val text = withMarkPlace(answer, joinsMark(measurer, answer, style, width))
        val laid = measurer.measure(text, style, constraints = Constraints(maxWidth = width), placeholders = markPlaceIn(text))
        return laid.lines(text).map { it.replace(JOINER, "").replace(PLACE, "#") }
    }

    /**
     * Every word and every meaning a board of pairs can show, at the widths where the mark does the most
     * harm: where the answer only just fits its line, where its last word does, and in the columns of a board
     * on screens 320 and 360 dp wide. A mark tied to the last word by a space cut the last letter off a word
     * that just fitted ("consiliu", "m"), and so did a tie without a width, at one width in many.
     */
    @Test
    fun theMarkOfAnAnswerCutsNoWord() {
        // read as the app reads it: the plain tests' reader (TestContent) uses JDBC, and used from inside
        // Robolectric it left the tests that ran after this one without their database driver
        val content = ContentStore.load(RuntimeEnvironment.getApplication())
        val words = content.words.values.filter { !it.proper && !it.simple.startsWith("-") }
        val answers = words.map { latin(it.simple) } + words.map { markup(it.shortGloss) }
        assertTrue("the words of the course were read: ${words.size}", words.size > 1000)
        var laidOut = 0
        var joined = 0
        for (scale in listOf(1f, 1.5f)) {
            val measurer = measurer(scale)
            fun width(text: AnnotatedString) = measurer.measure(text, style, softWrap = false).size.width
            for (answer in answers) {
                val whole = width(answer)
                val last = width(AnnotatedString(answer.text.substringAfterLast(' ')))
                for (width in setOf(whole, whole + 1, whole + 2, last, last + 1, last + 2, 318, 378)) {
                    val plain = measurer.measure(answer, style, constraints = Constraints(maxWidth = width)).lines(answer)
                    val lines = shown(measurer, answer, width)
                    val name = "'${answer.text}' with $width px, text at $scale: $lines"
                    // without its mark, what is shown is the plain answer, or the plain answer with a line
                    // ended sooner, between two words: read as one line, the two are the same
                    val unmarked = lines.map { it.removeSuffix("#").trim() }.filter { it.isNotEmpty() }
                    assertEquals("a word is cut for the mark of $name; plain $plain", plain.joinToString(" "), unmarked.joinToString(" "))
                    assertTrue("the mark costs $name more than a line; plain $plain", lines.size <= plain.size + 1)
                    assertEquals("the mark ends $name", 1, lines.count { it.endsWith("#") })
                    assertTrue("the mark ends $name", lines.last().endsWith("#"))
                    laidOut++
                    if (unmarked != plain) joined++
                }
            }
        }
        // the check is of both ways of setting the mark, and not of one alone
        assertTrue("the last word went down with its mark in $joined of $laidOut", joined > 500)
    }

    /** The cases this was written for, as they stand in a column of the board on the narrowest screen. */
    @Test
    fun theMarkGoesDownWithTheLastWordOrAlone() {
        assertEquals(listOf("buffoon,", "joker#"), shown(measurer(1f), markup("buffoon, joker"), 318))
        assertEquals(listOf("buffoon, joker#"), shown(measurer(1f), markup("buffoon, joker"), 378))
        // at 1.5 the word is exactly as wide as the column
        assertEquals(listOf("consilium", "#"), shown(measurer(1.5f), latin("consilium"), 318))
        assertFalse(joinsMark(measurer(1.5f), latin("consilium"), style, 318))
    }

    /** The lines of the answer that the button with this tag shows on screen, the mark as "#". */
    private fun linesOnScreen(tag: String): List<String> {
        // the button holds the answer twice, with the mark joined and free, and places one of the two
        val shown = rule.onAllNodes(
            hasAnyAncestor(hasTestTag(tag)) and SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().filter {
            it.layoutInfo.isPlaced && it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text?.contains(PLACE) == true
        }
        assertEquals("one text is shown in $tag", 1, shown.size)
        val results = ArrayList<TextLayoutResult>()
        shown[0].config[SemanticsActions.GetTextLayoutResult].action!!(results)
        val laid = results[0]
        return laid.lines(laid.layoutInput.text).map { it.replace(JOINER, "").replace(PLACE, "#") }
    }

    /**
     * The board itself, drawn at 320 dp with the text at 1.5: its buttons show the answer that the measuring
     * chose, the mark free after a word as wide as its column and joined to the last word of a meaning. The
     * tests above would not notice a button that chose well and then showed the other text.
     */
    @Test
    fun theBoardShowsTheAnswerThatWasChosen() {
        val all = ContentStore.load(RuntimeEnvironment.getApplication()).words.values
        val words = listOf(all.first { it.simple == "consilium" }, all.first { it.shortGloss == "work, toil" })
        val ex = PairsExercise(words.map { it.simple }, words.map { it.shortGloss }, words.associate { it.simple to it.shortGloss })
        // the board stands in a lesson with 20 dp to either side
        rule.setContent { LatinTheme { Column(Modifier.padding(horizontal = 20.dp)) { PairsView(ex, AnswerState(ex), onPair = {}) } } }
        rule.waitForIdle()
        assertEquals(listOf("consilium", "#"), linesOnScreen("latin-consilium"))
        assertEquals(listOf("work,", "toil#"), linesOnScreen("english-work, toil"))
    }

    private companion object {
        const val JOINER = "\u2060"
        const val PLACE = "\uFFFD"
    }
}
