package org.latinteacher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.latinteacher.app.exercise.Checker
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.QuestionKind
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import kotlin.random.Random

/** Builds every lesson of the course several times over and checks each exercise can be answered. */
class LessonBuilderTest {
    private val content = TestContent.content

    private fun everyLesson(check: (unit: Int, exercises: List<Exercise>) -> Unit) {
        for (seed in 1..8) {
            val builder = LessonBuilder(content, Random(seed))
            for (unit in content.units) {
                for (lesson in 0 until unit.lessons) check(unit.n, builder.build(unit.n, lesson))
            }
        }
    }

    private fun unitOf(key: String): Int = if (key.startsWith("person.")) 0 else content.explanations.getValue(key).unit

    @Test
    fun lessonsHaveTheRightLengthAndMix() {
        val kinds = HashSet<String>()
        everyLesson { unit, exercises ->
            assertTrue("unit $unit: ${exercises.size} exercises", exercises.size in 9..12)
            exercises.mapTo(kinds) { it::class.simpleName!! }
            assertTrue("unit $unit has a tile exercise", exercises.any { it is TilesExercise })
            assertTrue("unit $unit has a table", exercises.any { it is TableExercise })
        }
        assertEquals(setOf("ParseExercise", "GapExercise", "TilesExercise", "PairsExercise", "TableExercise"), kinds)
    }

    @Test
    fun sentencesNeverUseLaterGrammar() {
        everyLesson { unit, exercises ->
            for (ex in exercises) {
                val sentence = when (ex) {
                    is ParseExercise -> ex.sentence
                    is GapExercise -> ex.sentence
                    is TilesExercise -> ex.sentence
                    else -> null
                }
                if (sentence != null) assertTrue("${sentence.text} in unit $unit", sentence.unit <= unit)
            }
        }
    }

    @Test
    fun parseQuestionsAskOnlyWhatHasBeenTaught() {
        everyLesson { unit, exercises ->
            for (ex in exercises.filterIsInstance<ParseExercise>()) {
                assertTrue(ex.answer in ex.options)
                assertEquals(ex.options.size, ex.options.distinct().size)
                assertTrue(ex.options.size >= 2)
                when (ex.kind) {
                    QuestionKind.CASE -> {
                        assertEquals(ex.token.case, ex.answer)
                        for (case in ex.options) assertTrue("$case in unit $unit", unitOf("case.$case") <= unit)
                    }
                    QuestionKind.NUMBER -> assertEquals(ex.token.number, ex.answer)
                    QuestionKind.PERSON -> assertEquals(ex.token.person + ex.token.number, ex.answer)
                    QuestionKind.VERB_FORM -> {
                        assertEquals(Forms.verbForm(ex.token.formKey!!), ex.answer)
                        assertTrue(unitOf("mood.imp") <= unit)
                        if ("inf" in ex.options) assertTrue(unitOf("vform.inf") <= unit)
                    }
                    QuestionKind.TENSE -> {
                        assertEquals(ex.token.tense, ex.answer)
                        for (tense in ex.options) {
                            assertTrue("$tense in unit $unit", tense == "pres" || unitOf("tense.$tense") <= unit)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun gapsOfferOnlyKnownFormsAndOneRightAnswer() {
        everyLesson { unit, exercises ->
            for (ex in exercises.filterIsInstance<GapExercise>()) {
                assertEquals(ex.token.form, ex.answer)
                assertEquals(1, ex.options.count { it == ex.answer })
                assertEquals(ex.options.size, ex.options.distinct().size)
                assertTrue(ex.options.size >= 3)
                for (option in ex.options.filter { it != ex.answer }) {
                    val known = ex.token.options.first { it.form == option }
                    assertTrue("$option offered in unit $unit", known.unit <= unit)
                }
            }
        }
    }

    @Test
    fun tilesCanBuildTheTranslation() {
        everyLesson { _, exercises ->
            for (ex in exercises.filterIsInstance<TilesExercise>()) {
                val bank = ex.bank.toMutableList()
                for (tile in ex.sentence.tiles) assertTrue("$tile for ${ex.sentence.text}", bank.remove(tile))
                assertTrue(ex.sentence.text, Checker.tiles(ex, ex.sentence.tiles))
                assertFalse(ex.sentence.text, Checker.tiles(ex, ex.sentence.tiles.reversed()) && ex.sentence.tiles.size > 3
                    && ex.sentence.tiles != ex.sentence.tiles.reversed())
            }
        }
    }

    @Test
    fun tablesCanBeFilledFromTheBank() {
        everyLesson { unit, exercises ->
            for (ex in exercises.filterIsInstance<TableExercise>()) {
                assertTrue(ex.paradigm.unit <= unit)
                assertTrue(ex.blanks.size >= 2)
                val answers = ex.blanks.map { ex.answer(it) }
                val bank = ex.bank.toMutableList()
                for (a in answers) assertTrue("$a in ${ex.paradigm.id}", bank.remove(a))
                assertTrue(Checker.table(ex, answers))
                assertFalse(Checker.table(ex, answers.map { null }))
            }
        }
    }

    @Test
    fun pairsHaveOneMeaningEach() {
        everyLesson { _, exercises ->
            for (ex in exercises.filterIsInstance<PairsExercise>()) {
                assertTrue(ex.pairs.size in 4..5)
                assertEquals(ex.pairs.size, ex.pairs.values.distinct().size)
                assertEquals(ex.pairs.keys, ex.latin.toSet())
                assertEquals(ex.pairs.values.toSet(), ex.english.toSet())
                for (la in ex.latin) assertTrue(Checker.pair(ex, la, ex.pairs.getValue(la)))
            }
        }
    }
}
