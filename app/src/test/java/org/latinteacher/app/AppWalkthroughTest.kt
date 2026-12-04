package org.latinteacher.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.ui.AppViewModel
import org.latinteacher.app.ui.Screen
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Runs the real app on the JVM and plays it like a learner: reads the cards of
 * the first unit, answers a whole lesson (one answer wrong on purpose), and
 * checks that XP and progress are recorded. Saves a picture of each screen
 * under build/outputs/screens.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class AppWalkthroughTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val seen = HashSet<String>()

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/screens/$name.png")
    }

    private fun vm(): AppViewModel {
        var vm: AppViewModel? = null
        rule.activityRule.scenario.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        return vm!!
    }

    private fun waitForTag(tag: String) {
        rule.waitUntil(20_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Taps the tiles with these labels in order; a label used twice takes the next free tile. */
    private fun tapTiles(labels: List<String>) {
        val used = HashMap<String, Int>()
        for (label in labels) {
            val k = used.getOrDefault(label, 0)
            rule.onAllNodesWithTag("tile-$label")[k].performScrollTo().performClick()
            used[label] = k + 1
        }
    }

    private fun answer(ex: Exercise, correctly: Boolean) {
        when (ex) {
            is ParseExercise -> {
                val pick = if (correctly) ex.answer else ex.options.first { it != ex.answer }
                rule.onNodeWithTag("option-$pick").performScrollTo().performClick()
            }
            is GapExercise -> {
                val pick = if (correctly) ex.answer else ex.options.first { it != ex.answer }
                rule.onNodeWithTag("option-$pick").performScrollTo().performClick()
            }
            is TilesExercise -> tapTiles(if (correctly) ex.sentence.tiles else ex.sentence.tiles.reversed())
            is TableExercise -> {
                val answers = ex.blanks.map { ex.answer(it) }
                tapTiles(if (correctly) answers else answers.reversed())
            }
            is PairsExercise -> for (la in ex.latin) {
                rule.onNodeWithTag("latin-$la").performScrollTo().performClick()
                rule.onNodeWithTag("english-${ex.pairs.getValue(la)}").performScrollTo().performClick()
            }
        }
    }

    @Test
    fun aLearnerCanReadTheCardsAndFinishALesson() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        shot("01-path")

        rule.onNodeWithTag("unit-0").performClick()
        shot("02-unit")

        rule.onNodeWithTag("learn").performClick()
        val cards = content.cards.getValue(0)
        for (i in cards.indices) {
            rule.onNodeWithText(cards[i].title).assertIsDisplayed()
            shot("03-card-${i + 1}")
            rule.onNodeWithTag("card-next").performClick()
        }
        rule.waitForIdle()
        assertTrue(0 in vm.progress.cardsRead)

        rule.onNodeWithTag("start-lesson").performScrollTo().performClick()
        rule.waitForIdle()
        val session = vm.session
        assertNotNull(session)
        val planned = session!!.total
        var missed = false
        var steps = 0
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            // the first parse or gap exercise is answered wrongly, to see the explanation and the repeat
            val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
            if (seen.add(kind)) shot("04-exercise-$kind")
            answer(ex, correctly = !wrong)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
                if (wrong) {
                    missed = true
                    shot("05-feedback-wrong")
                } else if (seen.add("right-$kind")) {
                    shot("05-feedback-right-$kind")
                }
            } else {
                shot("05-pairs-done")
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            steps++
            assertTrue("the lesson does not end", steps < 40)
        }
        assertTrue(missed)
        assertEquals("the missed exercise came back once", planned + 1, steps)

        val done = vm.screen as Screen.LessonDone
        assertEquals(10, done.xp)                      // first time, one mistake: no bonus
        assertEquals(1, done.mistakes)
        shot("06-lesson-done")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(1, vm.progress.times(0, 0))
        assertEquals(10, vm.progress.totalXp)
        shot("07-unit-after")
    }

    @Test
    fun everyUnitOpensAndItsLessonsStart() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.runOnUiThread { vm.setUnlockAll(true) }
        val before = vm.progress.lessonsCompleted      // the other test may have run first
        for (unit in content.units) {
            rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
            for (card in content.cards.getValue(unit.n)) {
                rule.onNodeWithTag("card-title").assertTextEquals(card.title)
                rule.onNodeWithTag("card-next").performClick()
            }
            rule.waitForIdle()
            rule.runOnUiThread { vm.startLesson(unit.n, unit.lessons - 1) }
            rule.waitForIdle()
            var steps = 0
            while (vm.session != null) {
                val ex = vm.session!!.current!!
                if (unit.n in setOf(5, 8, 10) && seen.add("${unit.n}-${ex::class.simpleName}")) {
                    shot("10-unit${unit.n + 1}-${ex::class.simpleName}")
                }
                answer(ex, correctly = true)
                if (ex !is PairsExercise) {
                    rule.onNodeWithTag("check").performClick()
                    rule.onNodeWithTag("feedback-right").assertIsDisplayed()
                }
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
                steps++
                assertTrue(steps < 40)
            }
            rule.onNodeWithTag("xp-earned").assertIsDisplayed()
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        assertEquals(before + content.units.size, vm.progress.lessonsCompleted)
        rule.runOnUiThread { vm.open(Screen.Profile) }
        shot("11-profile")
    }
}
