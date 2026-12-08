package org.latinteacher.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performTextInput
import org.junit.rules.ExternalResource
import org.latinteacher.app.ui.Activity
import java.time.LocalDate
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import androidx.compose.ui.test.assertIsEnabled
import org.latinteacher.app.exercise.ReviewBuilder
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.FindExercise
import org.latinteacher.app.exercise.FindKind
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.PassageExercise
import org.latinteacher.app.exercise.TranslateExercise
import org.latinteacher.app.exercise.QuestionKind
import org.latinteacher.app.exercise.ScanExercise
import org.latinteacher.app.exercise.SyllableExercise
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.extras.PhoneSounds
import org.latinteacher.app.extras.Sound
import org.latinteacher.app.extras.SoundPlayer
import org.latinteacher.app.extras.Sounds
import org.latinteacher.app.progress.ProgressStore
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
    /**
     * Every test starts as a new install. Android keeps one view-model factory for the whole
     * process, holding the first test's application and so its files; a phone has one
     * application per process, a test run has one per test.
     */
    @get:Rule(order = 0)
    val fresh = object : ExternalResource() {
        override fun before() {
            val field = ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance")
            field.isAccessible = true
            field.set(null, null)
        }
    }

    /** The tour in large text sets the system's font size before the app starts. */
    @get:Rule(order = 0)
    val textSize = org.junit.rules.TestRule { base, description ->
        object : org.junit.runners.model.Statement() {
            override fun evaluate() {
                org.robolectric.RuntimeEnvironment.setFontScale(if ("LargeText" in description.methodName) 1.5f else 1f)
                base.evaluate()
            }
        }
    }

    /** What the app has asked to hear, in order. A list stands in the place of the phone's player of sounds. */
    private val heard = ArrayList<Sound>()

    /** How many sounds the app has asked for since the test began. */
    private var askedToHear = 0

    /** The learner's switch for the sounds, as the test last left it. */
    private var soundsOn = true

    @get:Rule(order = 0)
    val ears = object : ExternalResource() {
        override fun before() {
            Sounds.makePlayer = {
                object : SoundPlayer {
                    override fun play(sound: Sound) { heard += sound; askedToHear++ }
                    override fun close() = Unit
                }
            }
        }
        override fun after() {
            Sounds.makePlayer = { PhoneSounds(it) }
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    /**
     * What the app has asked to hear since this was last looked at: [sounds], in a build that has the sounds
     * and with the learner's switch on; otherwise nothing at all.
     */
    private fun assertHeard(vararg sounds: Sound) {
        rule.waitForIdle()
        assertEquals(if (Extras.sounds && soundsOn) sounds.toList() else emptyList(), heard.toList())
        heard.clear()
    }

    /**
     * The verdict on [ex], answered through [answer] and checked: one sound for the answer, or one for each
     * pair of a board. A translation in the learner's own words is judged by the learner, and makes no sound.
     */
    private fun assertVerdictHeard(ex: Exercise, correctly: Boolean) = when {
        ex is PairsExercise -> assertHeard(*Array(ex.latin.size) { Sound.RIGHT })
        ex is TranslateExercise && !correctly -> assertHeard()
        else -> assertHeard(if (correctly) Sound.RIGHT else Sound.WRONG)
    }

    private val seen = HashSet<String>()

    /** Units whose cards and exercises are pictured: 2.03, 2.07, 2.10, 2.12, and 3.01, 3.05, 3.08. */
    private val STAGE_TWO_SHOTS = setOf(13, 17, 20, 22, 24, 28, 31, 34, 37, 38, 40)

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/screens/$name.png")
        audit(name)
    }

    /**
     * The accessibility check, run on every screen that is pictured. Whatever can be tapped must be large
     * enough to hit (48 dp; 24 dp for a word or a syllable inside a line of text, as WCAG 2.2 allows), and
     * must say what it is to a screen reader.
     */
    private fun audit(screen: String) {
        val density = rule.activity.resources.displayMetrics.density
        for (node in rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()) {
            if (node.config.contains(SemanticsProperties.Disabled)) continue
            val tag = node.config.getOrNull(SemanticsProperties.TestTag) ?: "(no tag)"
            val kind = tag.substringBefore('-')
            val box = node.touchBoundsInRoot
            if (box.width <= 0f || box.height <= 0f) continue
            // half scrolled off the screen: it is measured when it is wholly in view
            if (node.boundsInRoot.width < node.size.width - 1 || node.boundsInRoot.height < node.size.height - 1) continue
            val w = (box.width / density).toInt()
            val h = (box.height / density).toInt()
            val least = if (kind in INLINE) 24 else 48
            if (w < least || h < least) faults.merge("$kind: smaller than $least dp", "$w x $h dp, $tag on $screen") { a, _ -> a }
            val said = node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text } +
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString(" ")
            // a symbol alone, such as a cross, is no name
            if (said.none { it.isLetterOrDigit() }) faults.merge("$kind: says nothing", "$tag on $screen") { a, _ -> a }
        }
        // one heading at least, so that a screen reader can jump to the top of the screen
        if (rule.onAllNodes(isHeading()).fetchSemanticsNodes().isEmpty()) {
            faults.merge("no heading: " + screen.substringBefore('-') + "-" + screen.substringAfter('-').substringBefore('-'), screen) { a, _ -> a }
        }
    }

    companion object {
        /** What is tapped inside running text or a table, where a 48 dp target cannot be had. */
        private val INLINE = setOf("word", "syl", "blank", "cell")
        private val faults = java.util.TreeMap<String, String>()

        @JvmStatic
        @org.junit.AfterClass
        fun everyScreenPassesTheAccessibilityCheck() {
            val report = java.io.File("build/outputs/accessibility.txt")
            report.parentFile.mkdirs()
            report.writeText(faults.entries.joinToString("\n") { "${it.key} (${it.value})" } + "\n")
            if (System.getProperty("a11y.strict", "true") == "true") {
                assertTrue("accessibility faults:\n" + report.readText(), faults.isEmpty())
            }
        }
    }

    /** Which volume the phone's volume keys set while the app is in front. */
    private fun volumeKeys(): Int {
        var stream = 0
        rule.activityRule.scenario.onActivity { stream = it.volumeControlStream }
        return stream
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
            is org.latinteacher.app.exercise.FindExercise -> {
                val pick = if (correctly) ex.answers.first()
                else ex.sentence.tokens.indices.first { it !in ex.answers && it != ex.about }
                rule.onNodeWithTag("word-$pick").performScrollTo().performClick()
            }
            is org.latinteacher.app.exercise.BuildExercise -> {
                val (wrong, n) = ex.traps.entries.first()
                tapTiles(if (correctly) ex.words else ex.words.toMutableList().also { it[n] = wrong })
            }
            is TableExercise -> {
                val answers = ex.blanks.map { ex.answer(it) }
                tapTiles(if (correctly) answers else answers.reversed())
            }
            is PairsExercise -> for (la in ex.latin) {
                rule.onNodeWithTag("latin-$la").performScrollTo().performClick()
                rule.onNodeWithTag("english-${ex.pairs.getValue(la)}").performScrollTo().performClick()
            }
            // the course's own words are marked right without asking; anything else goes to the learner
            is TranslateExercise -> rule.onNodeWithTag("translation-input").performScrollTo()
                .performTextInput(if (correctly) ex.sentence.translation else "I do not know")
            is PassageExercise -> {
                val pick = if (correctly) ex.answer else ex.options.first { it != ex.answer }
                rule.onNodeWithTag("answer-${ex.options.indexOf(pick)}").performScrollTo().performClick()
            }
            is ScanExercise -> {
                // once for long, twice for short; a wrong answer has the first syllable the other way
                var first = true
                for ((i, syllable) in ex.verse.syllables.withIndex()) {
                    if (!syllable.counted) continue
                    val long = if (first && !correctly) !syllable.long else syllable.long
                    first = false
                    repeat(if (long) 1 else 2) { rule.onNodeWithTag("syl-$i").performScrollTo().performClick() }
                }
            }
            is SyllableExercise -> {
                val pick = if (correctly) ex.answers.first() else ex.options.first { it !in ex.answers }
                rule.onNodeWithTag("option-$pick").performScrollTo().performClick()
            }
        }
    }

    /** The main screens, pictured under [name]: the path, a card, the tabs, a poem scanned, an exercise and its feedback. */
    private fun tour(name: String) {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        shot("$name-path")
        rule.onNodeWithTag("profile").performClick()
        shot("$name-profile")
        // the switch of the sounds stands further down than a small screen with large text shows at first
        if (Extras.sounds) {
            rule.onNodeWithTag("sounds").performScrollTo().assertIsDisplayed()
            shot("$name-profile-sounds")
        }
        rule.onNodeWithTag("sources-open").performScrollTo().performClick()
        rule.onNodeWithTag("sources-title").assertIsDisplayed()
        rule.onNodeWithTag("makers").assertIsDisplayed()
        for (i in vm.content!!.credits.indices) rule.onNodeWithTag("link-$i").assertExists()
        shot("$name-sources")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("privacy-open").performScrollTo().performClick()
        rule.onNodeWithTag("privacy-title").assertIsDisplayed()
        shot("$name-privacy")
        rule.runOnUiThread { vm.back() }
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("tab-practice").performClick()
        shot("$name-practice")
        rule.onNodeWithTag("tab-library").performClick()
        shot("$name-library")
        rule.onNodeWithTag("passage-amores-1-1a").performScrollTo().performClick()
        shot("$name-reader")
        rule.onNodeWithTag("word-0-0").performScrollTo().performClick()
        shot("$name-reader-word")
        rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
        shot("$name-reader-scanned")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("tab-reference").performClick()
        shot("$name-reference")
        rule.onNodeWithTag("section-tables").performClick()
        shot("$name-tables")
        rule.onNodeWithTag("tab-path").performClick()
        rule.onNodeWithTag("unit-0").performClick()
        shot("$name-unit")
        rule.onNodeWithTag("learn").performClick()
        shot("$name-card")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("start-lesson").performScrollTo().performClick()
        rule.waitForIdle()
        var wrong = false
        var steps = 0
        val kinds = HashSet<String>()
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            if (kinds.add(kind)) shot("$name-exercise-$kind")
            val miss = !wrong && (ex is ParseExercise || ex is GapExercise)
            answer(ex, correctly = !miss)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                if (miss) {
                    wrong = true
                    shot("$name-feedback-wrong")
                } else if (kinds.add("right")) {
                    shot("$name-feedback-right")
                }
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            assertTrue(++steps < 40)
        }
        shot("$name-lesson-done")
    }

    /** With the system's text at one and a half times its size, nothing is cut off and everything can still be reached. */
    @Test
    fun theMainScreensInLargeText() = tour("a11y-large")

    @Test
    @Config(qualifiers = "+night")
    fun theMainScreensInTheDark() = tour("a11y-dark")

    /** The same tour at 1080 by 1920 pixels, the shape the Play Store asks for in its pictures. */
    @Test
    @Config(qualifiers = "w360dp-h640dp-480dpi")
    fun theMainScreensAtStoreSize() = tour("store")

    /**
     * On the board of pairs nothing moves when a pair is matched or refused: the tick or the cross has its
     * place from the start. Device test 2 saw a matched meaning grow by a line on a phone 360 dp wide, and
     * push the meanings under it down. The board is played at 320 dp: there its longest meaning fits one line
     * and its mark does not, so that the meaning grows if the place is not kept. (At 360 dp the mark, which
     * is narrower than it was, fits after it, and the test would pass without the place.)
     */
    @Test
    @Config(qualifiers = "w320dp-h640dp-480dpi")
    fun aPairMatchedOrRefusedMovesNothingOnTheBoard() {
        waitForTag("path")
        val vm = vm()
        // The board is drawn by chance from the words of the lesson, and only a long meaning ever needed a
        // second line. So the longest meaning the board can hold is found over many draws, and the lesson is
        // started again until its board holds it.
        val builder = LessonBuilder(vm.content!!)
        val longest = (1..40).flatMap { (builder.build(0, 0).first() as PairsExercise).english }.maxBy { it.length }
        // The meaning that fits a line of this board without its mark and not with it: AnswerMarkTest
        // measures it so. Should the words of the lesson change, another such meaning has to be found.
        assertEquals("buffoon, joker", longest)
        rule.onNodeWithTag("unit-0").performClick()
        var ex: PairsExercise? = null
        var tries = 0
        while (ex == null || longest !in ex.english) {
            assertTrue("no board of the lesson holds '$longest'", tries++ < 60)
            rule.runOnUiThread {
                if (vm.session != null) vm.back()
                vm.startLesson(0, 0)
            }
            rule.waitForIdle()
            ex = vm.session!!.current as PairsExercise
        }

        val tags = ex.latin.map { "latin-$it" } + ex.english.map { "english-$it" }
        fun node(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode()
        fun places() = tags.associateWith { tag -> node(tag).let { it.positionInRoot to it.size } }
        val before = places()

        // A wrong pair first, with the long meaning in it: the cross stands for a moment, and is measured
        // while it stands. The clock is held so that the moment does not pass; a tap is only taken in once
        // the app is idle.
        val la = ex.latin.first { ex.pairs.getValue(it) != longest }
        rule.onNodeWithTag("latin-$la").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("english-$longest").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        rule.waitForIdle()
        assertTrue("the cross is shown", node("english-$longest").config.contains(SemanticsProperties.StateDescription))
        assertEquals("with a cross on a wrong pair", before, places())
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        for (word in ex.latin) {
            rule.onNodeWithTag("latin-$word").performClick()
            rule.onNodeWithTag("english-${ex.pairs.getValue(word)}").performClick()
            rule.waitForIdle()
            assertTrue("$word is matched", node("latin-$word").config.contains(SemanticsProperties.Disabled))
            assertEquals("after $word was matched", before, places())
        }
    }

    /**
     * In a list of answers too, the verdict moves nothing: an answer keeps its size when the tick or the
     * cross is set after it. The answers to the questions on the passages are the longest the app shows, and
     * many fill their last line; every question of every passage is asked once.
     */
    @Test
    @Config(qualifiers = "w360dp-h640dp-480dpi")
    fun theVerdictDoesNotResizeAnAnswerInAList() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        rule.onNodeWithTag("tab-library").performClick()
        var onTwoLines = 0
        var asked = 0
        for (passage in vm.content!!.passages) {
            rule.onNodeWithTag("passage-${passage.id}").performScrollTo().performClick()
            rule.onNodeWithTag("finish-reading").performClick()
            rule.waitForIdle()
            // each question once: one that was missed comes back at the end, and need not be seen again
            repeat(passage.questions.size) { n ->
                val ex = vm.session!!.current as PassageExercise
                fun sizes() = ex.options.indices.map { rule.onNodeWithTag("answer-$it").fetchSemanticsNode().size }
                val before = sizes()
                onTwoLines += before.count { it.height > before.minOf { size -> size.height } }
                heard.clear()
                answer(ex, correctly = false)
                rule.onNodeWithTag("check").performClick()
                rule.waitForIdle()
                assertVerdictHeard(ex, correctly = false)
                val marked = ex.options.indices.count {
                    rule.onNodeWithTag("answer-$it").fetchSemanticsNode().config.contains(SemanticsProperties.StateDescription)
                }
                assertEquals("the right answer and the wrong pick are marked", 2, marked)
                assertEquals("question ${n + 1} of ${passage.id}", before, sizes())
                asked++
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
            }
            rule.runOnUiThread {
                var steps = 0
                while (vm.screen != Screen.Library && steps++ < 5) vm.back()
            }
            rule.waitForIdle()
            assertEquals(Screen.Library, vm.screen)
        }
        assertEquals("every question of every passage was asked", vm.content!!.passages.sumOf { it.questions.size }, asked)
        assertTrue("answers of more than one line were among them", onTwoLines > 0)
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
        val before = vm.progress.lessonsCompleted
        val kindsHeard = HashSet<String>()
        for (unit in content.units) {
            rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
            for ((i, card) in content.cards.getValue(unit.n).withIndex()) {
                rule.onNodeWithTag("card-title").assertTextEquals(card.title)
                if (unit.n in STAGE_TWO_SHOTS) shot("12-unit${unit.n + 1}-card-${i + 1}")
                rule.onNodeWithTag("card-next").performClick()
            }
            rule.waitForIdle()
            rule.runOnUiThread { vm.startLesson(unit.n, unit.lessons - 1) }
            rule.waitForIdle()
            var steps = 0
            while (vm.session != null) {
                val ex = vm.session!!.current!!
                val pictured = unit.n in setOf(5, 8, 10) + STAGE_TWO_SHOTS && seen.add("${unit.n}-${ex::class.simpleName}")
                if (pictured) shot("10-unit${unit.n + 1}-${ex::class.simpleName}")
                heard.clear()
                answer(ex, correctly = true)
                if (ex !is PairsExercise) {
                    rule.onNodeWithTag("check").performClick()
                    rule.onNodeWithTag("feedback-right").assertIsDisplayed()
                    if (pictured && unit.n in STAGE_TWO_SHOTS) shot("10-unit${unit.n + 1}-${ex::class.simpleName}-checked")
                }
                assertVerdictHeard(ex, correctly = true)
                kindsHeard += ex::class.simpleName!!
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
                if (vm.session == null) assertHeard(Sound.LESSON) else assertHeard()
                steps++
                assertTrue(steps < 40)
            }
            rule.onNodeWithTag("xp-earned").assertIsDisplayed()
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        assertEquals(before + content.units.size, vm.progress.lessonsCompleted)
        // the verdict was listened for on every kind of exercise a lesson can hold: all but the questions on a
        // passage, which are heard where the passages are read
        assertEquals(setOf("PairsExercise", "ParseExercise", "GapExercise", "TilesExercise", "FindExercise", "BuildExercise",
            "TableExercise", "TranslateExercise", "ScanExercise", "SyllableExercise"), kindsHeard)
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-2"))
        rule.onNodeWithTag("stage-2").assertIsDisplayed()
        shot("13-path-stage2")
        rule.runOnUiThread { vm.open(Screen.Profile) }
        shot("11-profile")
    }

    /**
     * The questions that are new in Stage 3: active or passive, the tense a participle makes with sum,
     * the degree of an adjective, what a case is doing, what answer a question expects, and the word a
     * relative refers to. Each is found in a lesson, pictured, answered and pictured again.
     */
    @Test
    fun theNewQuestionsOfStageThreeAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = ""): (Exercise) -> Boolean =
            { it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) }
        val wanted = listOf(
            Triple("voice", "3.01", parse(QuestionKind.VOICE)),
            Triple("compound", "3.02", parse(QuestionKind.COMPOUND)),
            Triple("antecedent", "3.05", { ex: Exercise -> ex is FindExercise && ex.kind == FindKind.ANTECEDENT }),
            Triple("use-question", "3.06", parse(QuestionKind.USE, "q.")),
            Triple("use-ablative", "3.08", parse(QuestionKind.USE, "abl.")),
            Triple("degree", "3.08", parse(QuestionKind.DEGREE)),
        )
        showQuestions(vm, "14-stage3", wanted, missed = setOf("voice", "use-ablative"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-3"))
        rule.onNodeWithTag("stage-3").assertIsDisplayed()
        shot("13-path-stage3")
    }

    /**
     * The questions that are new in Stage 4: which participle, which infinitive (in one word and in two),
     * the ablative absolute, the accusative that is the subject of an infinitive, and the deponent.
     */
    @Test
    fun theNewQuestionsOfStageFourAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = "", two: Boolean? = null): (Exercise) -> Boolean =
            { it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) && (two == null || (it.partner != null) == two) }
        val wanted = listOf(
            Triple("participle", "4.01", parse(QuestionKind.PARTICIPLE)),
            Triple("ablative-absolute", "4.02", parse(QuestionKind.USE, "abl.absolute")),
            Triple("infinitive", "4.03", parse(QuestionKind.INFINITIVE, "perf", two = false)),
            Triple("infinitive-two-words", "4.04", parse(QuestionKind.INFINITIVE, two = true)),
            Triple("accusative-subject", "4.04", parse(QuestionKind.USE, "acc.subject")),
            Triple("deponent", "4.05", parse(QuestionKind.VOICE, "dep")),
        )
        showQuestions(vm, "15-stage4", wanted, missed = setOf("deponent", "accusative-subject"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-4"))
        rule.onNodeWithTag("stage-4").assertIsDisplayed()
        shot("13-path-stage4")
    }

    /**
     * The questions that are new in Stage 5: indicative or subjunctive, the tense of a subjunctive, the
     * verb in the subjunctive to be tapped, and why a verb is in the subjunctive, once for each unit.
     */
    @Test
    fun theNewQuestionsOfStageFiveAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = "", subjunctive: Boolean? = null): (Exercise) -> Boolean = {
            it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) &&
                (subjunctive == null || Forms.subjunctive(it.token.formKey ?: "") == subjunctive)
        }
        val unit = vm.content!!.units.first { it.id == "5.01" }
        rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
        rule.waitForIdle()
        shot("18-stage5-card")
        rule.runOnUiThread { vm.back() }
        rule.waitForIdle()
        val wanted = listOf(
            Triple("mood", "5.01", parse(QuestionKind.VERB_FORM, "subj")),
            Triple("why-main-clause", "5.01", parse(QuestionKind.USE, "subj.")),
            Triple("find-subjunctive", "5.01", { ex: Exercise -> ex is FindExercise && ex.kind == FindKind.MOOD }),
            Triple("tense", "5.02", parse(QuestionKind.TENSE, subjunctive = true)),
            Triple("why-purpose-or-result", "5.02", parse(QuestionKind.USE, "subj.")),
            Triple("why-cum", "5.03", parse(QuestionKind.USE, "subj.cum")),
            Triple("why-reported-question", "5.04", parse(QuestionKind.USE, "subj.question")),
        )
        showQuestions(vm, "18-stage5", wanted, missed = setOf("why-purpose-or-result", "tense"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-5"))
        rule.onNodeWithTag("stage-5").assertIsDisplayed()
        rule.onNodeWithText("Stage 5 · The subjunctive").assertIsDisplayed()
        shot("13-path-stage5")
    }

    /**
     * The questions that are new in Stage 6: how a condition is meant, why the main clause of one is in
     * the subjunctive, gerund or gerundive and what it is doing, the supine, and the two imperatives.
     */
    @Test
    fun theNewQuestionsOfStageSixAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = "", key: String = ""): (Exercise) -> Boolean = {
            it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) && (it.token.formKey ?: "").startsWith(key)
        }
        for ((id, name) in listOf("6.01" to "conditions", "6.02" to "gerund", "6.03" to "supine")) {
            val unit = vm.content!!.units.first { it.id == id }
            rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
            rule.waitForIdle()
            shot("19-stage6-card-$name")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        val wanted = listOf(
            Triple("condition", "6.01", parse(QuestionKind.USE, "cond.")),
            Triple("condition-unreal", "6.01", parse(QuestionKind.USE, "cond.unreal")),
            Triple("why-would", "6.01", parse(QuestionKind.USE, "subj.would")),
            Triple("which-verbal", "6.02", parse(QuestionKind.VERBAL, "ger")),
            Triple("gerundive-doing", "6.02", parse(QuestionKind.USE, "gv.must")),
            Triple("gerund-doing", "6.02", parse(QuestionKind.USE, "gv.noun")),
            Triple("supine", "6.03", parse(QuestionKind.VERBAL, "sup")),
            Triple("deponent-order", "6.03", parse(QuestionKind.VERB_FORM, "imp", "imp.pass.")),
            Triple("future-order", "6.03", parse(QuestionKind.VERB_FORM, "imp.fut")),
        )
        showQuestions(vm, "19-stage6", wanted, missed = setOf("condition-unreal", "which-verbal", "future-order"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-6"))
        rule.onNodeWithTag("stage-6").assertIsDisplayed()
        rule.onNodeWithText("Stage 6 · Conditions, gerund and supine").assertIsDisplayed()
        shot("13-path-stage6")
    }

    /** Stage 7: what makes a syllable long or short, and a hexameter and a pentameter to scan. */
    @Test
    fun theVerseQuestionsOfStageSevenAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        for ((id, name) in listOf("7.01" to "syllables", "7.02" to "hexameter", "7.03" to "couplet", "7.04" to "poets")) {
            val unit = vm.content!!.units.first { it.id == id }
            rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
            rule.waitForIdle()
            shot("20-stage7-card-$name")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        fun scan(metre: String, elision: Boolean = false): (Exercise) -> Boolean = {
            it is ScanExercise && it.verse.metre == metre && (!elision || it.verse.syllables.any { s -> s.elided })
        }
        val wanted = listOf(
            Triple("syllable", "7.01", { ex: Exercise -> ex is SyllableExercise && "pos" in ex.answers }),
            Triple("syllable-short", "7.01", { ex: Exercise -> ex is SyllableExercise && "short" in ex.answers }),
            Triple("scan-hexameter", "7.02", scan("hexameter")),
            Triple("scan-elision", "7.02", scan("hexameter", elision = true)),
            Triple("scan-pentameter", "7.03", scan("pentameter")),
            Triple("scan-couplet", "7.03", { ex: Exercise -> ex is ScanExercise && ex.line == 0 && ex.sentence.verse.size == 2 }),
        )
        showQuestions(vm, "20-stage7", wanted, missed = setOf("syllable-short", "scan-elision", "scan-couplet"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-7"))
        rule.onNodeWithTag("stage-7").assertIsDisplayed()
        rule.onNodeWithText("Stage 7 · Verse").assertIsDisplayed()
        shot("13-path-stage7")
    }

    /**
     * Finds each wanted question in a lesson of its unit, pictures it, answers it (wrongly for the
     * names in [missed], to show what a miss looks like) and pictures it again.
     */
    private fun showQuestions(
        vm: AppViewModel,
        shots: String,
        wanted: List<Triple<String, String, (Exercise) -> Boolean>>,
        missed: Set<String>,
    ) {
        for ((name, id, isWanted) in wanted) {
            val unit = vm.content!!.units.first { it.id == id }
            var found = false
            var tries = 0
            while (!found) {
                assertTrue("no lesson of $id asks about $name", tries < 60)
                rule.runOnUiThread { vm.startLesson(unit.n, tries % unit.lessons) }
                rule.waitForIdle()
                tries++
                val at = vm.session!!.queue.indexOfFirst(isWanted)
                if (at >= 0) {
                    repeat(at) {
                        val ex = vm.session!!.current!!
                        answer(ex, correctly = true)
                        if (ex !is PairsExercise) rule.onNodeWithTag("check").performClick()
                        rule.onNodeWithTag("continue").performClick()
                        rule.waitForIdle()
                    }
                    val ex = vm.session!!.current!!
                    assertTrue(isWanted(ex))
                    shot("$shots-$name")
                    val wrong = name in missed
                    answer(ex, correctly = !wrong)
                    rule.onNodeWithTag("check").performClick()
                    rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
                    shot("$shots-$name-checked")
                    found = true
                }
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
            }
        }
    }

    /**
     * Writing a translation: the learner's own words are set beside the course's and the learner says
     * whether they had the sense; the course's own words are marked right at once.
     */
    @Test
    fun aTranslationIsWrittenAndCompared() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.runOnUiThread { vm.setUnlockAll(true) }
        val unit = content.units.first { it.id == "2.05" }
        fun open(): TranslateExercise {
            repeat(60) { tries ->
                rule.runOnUiThread { vm.startLesson(unit.n, tries % unit.lessons) }
                rule.waitForIdle()
                val at = vm.session!!.queue.indexOfFirst { it is TranslateExercise }
                // not the last exercise: answering that one ends the lesson, and there is no session left to look at
                if (at >= 0 && at < vm.session!!.queue.size - 1) {
                    repeat(at) {
                        val ex = vm.session!!.current!!
                        answer(ex, correctly = true)
                        if (ex !is PairsExercise) rule.onNodeWithTag("check").performClick()
                        rule.onNodeWithTag("continue").performClick()
                        rule.waitForIdle()
                    }
                    return vm.session!!.current as TranslateExercise
                }
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
            }
            throw AssertionError("no lesson of ${unit.id} asks for a translation")
        }

        // other words than the course's: compare, and judge
        var ex = open()
        shot("16-translate")
        rule.onNodeWithTag("check").assertIsNotEnabled()
        heard.clear()
        rule.onNodeWithTag("translation-input").performTextInput("Something of my own")
        rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("reference").assertTextEquals(ex.sentence.translation)
        shot("16-translate-compared")
        val before = vm.session!!.completed
        rule.onNodeWithTag("rate-right").performClick()
        rule.waitForIdle()
        // the learner judged it, not the app: nothing is heard, for "I had it" or for "I missed it"
        assertHeard()
        assertEquals(before + 1, vm.session!!.completed)
        assertEquals(0, vm.session!!.mistakes)
        rule.runOnUiThread { vm.back() }
        rule.waitForIdle()

        // "I missed it": the sentence comes back at the end, like any missed exercise
        ex = open()
        heard.clear()
        rule.onNodeWithTag("translation-input").performTextInput("No idea")
        rule.onNodeWithTag("check").performClick()
        val queued = vm.session!!.queue.size
        rule.onNodeWithTag("rate-wrong").performClick()
        rule.waitForIdle()
        assertHeard()
        assertEquals(1, vm.session!!.mistakes)
        assertEquals(queued + 1, vm.session!!.queue.size)
        assertEquals(ex, vm.session!!.queue.last())
        rule.runOnUiThread { vm.back() }
        rule.waitForIdle()

        // the course's own words, whatever the capitals and stops
        ex = open()
        rule.onNodeWithTag("translation-input").performTextInput(ex.sentence.translation.uppercase().trimEnd('.', ':', '?', '!'))
        heard.clear()
        rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("feedback-right").assertIsDisplayed()
        assertHeard(Sound.RIGHT)
        shot("16-translate-same")
    }

    /**
     * The placement test: offered before the first lesson; two stages passed and the third failed
     * opens the units of the first two.
     */
    @Test
    fun thePlacementTestOpensTheStagesThatArePassed() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.onNodeWithTag("placement-card").assertIsDisplayed()
        shot("17-path-placement-offer")
        rule.onNodeWithTag("placement-card").performClick()
        rule.onNodeWithTag("placement-title").assertIsDisplayed()
        shot("17-placement-intro")
        rule.onNodeWithTag("placement-begin").performClick()
        rule.waitForIdle()
        val session = vm.session!!
        assertEquals(Activity.PLACEMENT, session.activity)
        assertEquals(content.units.maxOf { it.stage } * LessonBuilder.PLACEMENT_QUESTIONS, session.total)
        var asked = 0
        var pictured = false
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val stage = vm.session!!.stage
            val sentence = when (ex) {
                is ParseExercise -> ex.sentence
                is GapExercise -> ex.sentence
                is FindExercise -> ex.sentence
                is ScanExercise -> ex.sentence
                is SyllableExercise -> ex.sentence
                else -> throw AssertionError("not a question on one sentence: $ex")
            }
            assertEquals(stage, content.units[sentence.unit].stage)
            if (stage == 3 && !pictured) {
                shot("17-placement-question")
                pictured = true
            }
            // the first two stages are known; the third is not
            heard.clear()
            answer(ex, correctly = stage < 3)
            rule.onNodeWithTag("check").performClick()
            rule.onNodeWithTag(if (stage < 3) "feedback-right" else "feedback-wrong").assertIsDisplayed()
            assertVerdictHeard(ex, correctly = stage < 3)
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            // the end of the test is not a lesson finished: it has no sound
            assertHeard()
            asked++
            assertTrue(asked < 56)
        }
        // six right answers pass a stage; the third wrong one ends the test
        assertEquals(2 * LessonBuilder.PLACEMENT_PASS + 3, asked)
        val done = vm.screen as Screen.PlacementDone
        assertEquals(2, done.stages)
        assertEquals(24, done.start)
        assertEquals(12, done.right)
        rule.onNodeWithTag("placement-result").assertTextEquals("Start at Unit 25")
        shot("17-placement-done")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Path, vm.screen)

        val progress = vm.progress
        assertEquals(24, progress.placed)
        assertEquals(23, progress.reached)
        assertEquals(0, progress.totalXp)
        assertTrue(progress.items.isEmpty())                                   // nothing was learnt, so nothing to review
        assertTrue(progress.unlocked(content.units[24], content.units))
        assertFalse(progress.unlocked(content.units[25], content.units))
        assertTrue(content.passages.filter { it.unit < 24 }.all { progress.unlocked(it, content.units) })
        rule.onAllNodesWithTag("placement-card").assertCountEquals(0)
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("unit-25"))
        rule.onNodeWithTag("unit-24").assertIsDisplayed()
        shot("17-path-after-placement")

        // taken again, it starts at the third stage; passing that and the fourth opens everything
        rule.runOnUiThread { vm.open(Screen.Profile) }
        rule.onNodeWithTag("placement-open").performScrollTo().performClick()
        rule.onNodeWithTag("placement-begin").performClick()
        rule.waitForIdle()
        assertEquals(3, vm.session!!.stage)
        while (vm.session != null) {
            answer(vm.session!!.current!!, correctly = true)
            rule.onNodeWithTag("check").performClick()
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        assertEquals(null, (vm.screen as Screen.PlacementDone).start)
        assertEquals(content.units.size, vm.progress.placed)
        shot("17-placement-all")
    }

    /**
     * Turning the phone makes Android build the screen again. On the emulator that emptied the exercise in hand:
     * pairs already matched and tiles already placed were gone. What was entered stays, and so does the verdict on it.
     */
    @Test
    fun turningThePhoneKeepsTheAnswerInHand() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.startLesson(0, 0) }
        rule.waitForIdle()
        val kinds = HashSet<String>()
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            answer(ex, correctly = true)
            if (kinds.add(ex::class.simpleName!!)) {
                // entered and not yet checked
                rule.activityRule.scenario.recreate()
                rule.waitForIdle()
                assertSame("the exercise is the one that was on screen", ex, vm().session?.current)
                rule.onNodeWithTag(if (ex is PairsExercise) "continue" else "check").assertIsEnabled()
                if (ex !is PairsExercise) {
                    rule.onNodeWithTag("check").performClick()
                    rule.activityRule.scenario.recreate()
                    rule.waitForIdle()
                    rule.onNodeWithTag("feedback-right").assertIsDisplayed()
                }
            } else if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        assertTrue("several kinds of exercise were turned: $kinds", kinds.size >= 3)
        assertEquals("nothing was marked wrong for being turned", 0, (vm.screen as Screen.LessonDone).mistakes)
    }

    /**
     * Opened from the home screen when it was first opened some other way (an installer's "Open" button), Android
     * starts a second copy of the screen on top of the first. The second steps aside; the first, the root, stays.
     */
    @Test
    fun aSecondCopyOfTheAppStepsAside() {
        waitForTag("path")
        val fromHome = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val second = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, fromHome)
        org.robolectric.Shadows.shadowOf(second.get()).setIsTaskRoot(false)
        second.create()
        assertTrue("the copy on top closes itself", second.get().isFinishing)
        second.destroy()
        // opened on top for some other reason than the home screen's icon, a copy is left alone
        val other = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, android.content.Intent())
        org.robolectric.Shadows.shadowOf(other.get()).setIsTaskRoot(false)
        other.create()
        assertFalse("only the home screen's request is turned away", other.get().isFinishing)
        other.destroy()
        assertFalse("the first stays", rule.activity.isFinishing)
        rule.onNodeWithTag("path").assertIsDisplayed()
    }

    /** The card in hand is kept when the screen is built again, and so is the question whether to leave a lesson. */
    @Test
    fun turningThePhoneKeepsTheCardAndTheQuestion() {
        waitForTag("path")
        val vm = vm()
        rule.onNodeWithTag("unit-0").performClick()
        rule.onNodeWithTag("learn").performClick()
        rule.onNodeWithTag("card-next").performClick()
        val cards = vm.content!!.cards.getValue(0).size
        rule.onNodeWithText("2 / $cards").assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("2 / $cards").assertIsDisplayed()
        rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
        rule.waitForIdle()
        rule.onNodeWithTag("quit").performClick()
        rule.onNodeWithText(rule.activity.getString(R.string.quit_title)).assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText(rule.activity.getString(R.string.quit_title)).assertIsDisplayed()
    }

    /** The screen in front: the one the test began with, until Android has ended the app and started it afresh. */
    private var afresh: org.robolectric.android.controller.ActivityController<MainActivity>? = null

    /**
     * What Android does to an app left in the background when it wants the memory: it asks the app what to
     * keep, ends it, and when the learner comes back builds everything anew and hands the note back. Nothing
     * else is carried over: the view model is a new one. Returns the new view model.
     */
    private fun endTheAppAndComeBack(): AppViewModel {
        val note = android.os.Bundle()
        val old = afresh
        if (old == null) {
            rule.activityRule.scenario.onActivity {
                androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(it, note)
            }
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.DESTROYED)
        } else {
            old.saveInstanceState(note).pause().stop().destroy()
        }
        val next = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup(note)
        afresh = next
        rule.waitForIdle()
        return ViewModelProvider(next.get())[AppViewModel::class.java]
    }

    /**
     * Left in the background in the middle of a lesson, the app may be ended by Android. Coming back, the
     * learner finds the same exercise with what they had entered, checked or not, and the lesson ends with
     * the same count as if nothing had happened: once done, one mistake.
     */
    @Test
    fun aLessonIsTakenUpAgainAfterAndroidEndsTheApp() {
        waitForTag("path")
        var vm = vm()
        rule.onNodeWithTag("unit-0").performClick()
        rule.onNodeWithTag("start-lesson").performClick()
        rule.waitForIdle()
        val kinds = HashSet<String>()
        var missed = false
        heard.clear()
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
            if (wrong) missed = true
            answer(ex, correctly = !wrong)
            // the first of each kind, and the one answered wrongly
            if (kinds.add(ex::class.simpleName!!) || wrong) {
                // entered and not yet checked
                var before = vm.session!!.told()
                val first = vm
                vm = endTheAppAndComeBack()
                waitForTag("quit")
                assertTrue("it is another run of the app", vm !== first && vm.life != first.life)
                assertEquals(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson), vm.stack.toList())
                assertEquals("the lesson as it stood, with what was entered", before, vm.session!!.told())
                assertEquals(ex, vm.session!!.current)
                rule.onNodeWithTag(if (ex is PairsExercise) "continue" else "check").assertIsEnabled()
                // a board's pairs were heard as they were made; the lesson coming back makes no sound
                if (ex is PairsExercise) assertVerdictHeard(ex, correctly = true) else assertHeard()
                if (ex !is PairsExercise) {
                    // checked, and the verdict on screen
                    rule.onNodeWithTag("check").performClick()
                    rule.waitForIdle()
                    assertVerdictHeard(ex, correctly = !wrong)
                    before = vm.session!!.told()
                    vm = endTheAppAndComeBack()
                    waitForTag("continue")
                    assertEquals("the lesson with its verdict", before, vm.session!!.told())
                    rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
                    // the verdict is shown again, and is not heard again
                    assertHeard()
                }
            } else {
                if (ex !is PairsExercise) rule.onNodeWithTag("check").performClick()
                assertVerdictHeard(ex, correctly = !wrong)
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            if (vm.session == null) assertHeard(Sound.LESSON) else assertHeard()
        }
        assertTrue("several kinds of exercise were in hand when the app was ended: $kinds", kinds.size >= 3)
        assertTrue("one was answered wrongly", missed)
        val done = vm.screen as Screen.LessonDone
        assertEquals("the one mistake was counted once", 1, done.mistakes)
        assertEquals(org.latinteacher.app.progress.Streak.lessonXp(firstTime = true, mistakes = 1), done.xp)
        assertEquals("the lesson is done once", 1, vm.progress.times(0, 0))
        assertEquals("and earned its XP once", done.xp, vm.progress.days.values.sum())
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals("from the end of the lesson, back to its unit", Screen.UnitDetail(0), vm.screen)

        // closed and opened again with nothing kept: the path, and no lesson
        rule.runOnUiThread { vm.startLesson(0, 1) }
        rule.waitForIdle()
        assertEquals("a lesson is in hand", Screen.Lesson, vm.screen)
        val note = org.latinteacher.app.ui.KeptLesson.write(vm.stack.toList(), vm.session!!)
        assertTrue("and its note can be read", org.latinteacher.app.ui.KeptLesson.read(note, vm.content!!) != null)
        // then with that very note sent from outside, in the intent that opens the app, as any app can send it:
        // as Android keeps it, and as plain text. Only what Android kept is taken up.
        val starts = listOf<(android.content.Intent) -> Unit>(
            { },
            { it.putExtra("lesson", android.os.Bundle().apply { putString("lesson", note) }) },
            { it.putExtra("lesson", note) },
        )
        for (extras in starts) {
            afresh!!.pause().stop().destroy()
            val intent = android.content.Intent(vm.getApplication<android.app.Application>(), MainActivity::class.java).also(extras)
            val plain = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, intent).setup()
            afresh = plain
            waitForTag("path")
            val last = ViewModelProvider(plain.get())[AppViewModel::class.java]
            assertEquals(null, last.session)
            assertEquals(listOf<Screen>(Screen.Path), last.stack.toList())
        }
    }

    /** The languages marked on the text of the node with this tag, as a screen reader is given them. */
    private fun languagesOf(tag: String): Set<String> =
        rule.onAllNodesWithTag(tag)[0].fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty()
            .flatMap { text -> text.spanStyles.mapNotNull { it.item.localeList } }
            .flatMap { list -> list.map { it.toLanguageTag() } }.toSet()

    /** The pieces of this text that are marked as Latin. */
    private fun latinIn(text: androidx.compose.ui.text.AnnotatedString): List<String> = text.spanStyles
        .filter { span -> span.item.localeList?.map { it.toLanguageTag() } == listOf("la") }
        .map { text.text.substring(it.start, it.end) }

    /**
     * Latin on screen carries its language, so that a screen reader or a braille display can treat it as
     * Latin; the English beside it carries none. Seen in the markup of the course's own texts, in the
     * app's sentences that name a Latin word, and on every exercise of a first lesson.
     */
    @Test
    fun latinIsMarkedAsLatin() {
        val markup = { text: String -> org.latinteacher.app.ui.markup(text) }
        val marked = markup("The ending *-am* marks the **object** of *amat*.")
        assertEquals(listOf("-am", "amat"), latinIn(marked))
        assertEquals("no other language is named", 2, marked.spanStyles.count { it.item.localeList != null })

        // bold italics: what the author wrote, printed after an answer
        val both = markup("The author wrote ***arma virumque cano.***")
        assertEquals("The author wrote arma virumque cano.", both.text)
        val span = both.spanStyles.single { it.item.localeList != null }
        assertEquals("arma virumque cano.", both.text.substring(span.start, span.end))
        assertEquals(androidx.compose.ui.text.font.FontWeight.Bold, span.item.fontWeight)
        assertEquals(androidx.compose.ui.text.font.FontStyle.Italic, span.item.fontStyle)

        // a word filled into one of the app's sentences in bold alone would carry no mark: only the three
        // that print English may do so. Latin is filled in as *%1$s* or ***%1$s***.
        val boldOnly = Regex("""<string name="(\w+)">[^<]*(?<!\*)\*\*%\d\$[sd]\*\*(?!\*)""")
        assertEquals(setOf("use_answer", "tiles_answer", "passage_answer"),
            boldOnly.findAll(java.io.File("src/main/res/values/strings.xml").readText()).map { it.groupValues[1] }.toSet())

        // the sentences that R6 changed: each marks the Latin word it is given, and shows no star
        val naming = listOf(
            R.string.gap_answer, R.string.find_answer, R.string.build_right, R.string.build_answer,
            R.string.table_answer, R.string.syll_answer, R.string.scan_feet, R.string.gap_word,
            R.string.q_case, R.string.q_number, R.string.q_person, R.string.q_verb_form, R.string.q_tense,
            R.string.q_voice, R.string.q_voice_dep, R.string.q_degree, R.string.q_compound, R.string.q_use_case,
            R.string.q_use_subjunctive, R.string.q_use_condition, R.string.q_use_verbal, R.string.q_verbal,
            R.string.q_find_antecedent, R.string.q_participle, R.string.q_infinitive, R.string.q_find_agrees,
            R.string.q_find_object, R.string.q_find_subject,
        )
        for (id in naming) {
            val name = rule.activity.resources.getResourceEntryName(id)
            val text = markup(rule.activity.getString(id, "amat", "other"))
            assertEquals(name, listOf("amat"), latinIn(text))
            assertFalse(name, '*' in text.text)
        }
        val enclitic = markup(rule.activity.getString(R.string.word_with_enclitic, "populus", "que", "and"))
        assertEquals(listOf("populus", "que"), latinIn(enclitic))

        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.startLesson(0, 0) }
        rule.waitForIdle()
        val latin = setOf("la")
        val checked = HashSet<String>()
        var missed = false
        var steps = 0
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            when (ex) {
                is PairsExercise -> {
                    val la = ex.latin.first()
                    assertEquals("a Latin word to match", latin, languagesOf("latin-$la"))
                    assertEquals("its English meaning", emptySet<String>(), languagesOf("english-${ex.pairs.getValue(la)}"))
                    checked.add(kind)
                }
                is GapExercise -> {
                    assertEquals("a form to put in the gap", latin, languagesOf("option-${ex.answer}"))
                    checked.add(kind)
                }
                is ParseExercise -> {
                    assertEquals("the name of a form", emptySet<String>(), languagesOf("option-${ex.answer}"))
                    val prompt = rule.onNodeWithTag("prompt").fetchSemanticsNode().config
                        .getOrNull(SemanticsProperties.Text).orEmpty().first()
                    if (ex.token.form in prompt.text) {
                        assertTrue("the word asked about: ${prompt.text}", latinIn(prompt).any { ex.token.form in it })
                    }
                    checked.add(kind)
                }
                is TilesExercise -> {
                    assertEquals("an English tile", emptySet<String>(), languagesOf("tile-${ex.sentence.tiles.first()}"))
                    checked.add(kind)
                }
                is org.latinteacher.app.exercise.BuildExercise -> {
                    assertEquals("a Latin tile", latin, languagesOf("tile-${ex.words.first()}"))
                    checked.add(kind)
                }
                is TableExercise -> {
                    assertEquals("a form for the table", latin, languagesOf("tile-${ex.answer(ex.blanks.first())}"))
                    checked.add(kind)
                }
                is FindExercise -> {
                    assertEquals("a word of the sentence", latin, languagesOf("word-${ex.answers.first()}"))
                    checked.add(kind)
                }
                else -> Unit
            }
            // one gap is missed, to see the answer that is then printed
            val wrong = !missed && ex is GapExercise
            answer(ex, correctly = !wrong)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                val feedback = rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").fetchSemanticsNode()
                    .config.getOrNull(SemanticsProperties.Text).orEmpty()
                if (wrong) {
                    missed = true
                    val form = (ex as GapExercise).answer
                    val line = markup(rule.activity.getString(R.string.gap_answer, form)).text
                    assertTrue("the missing form is printed as Latin", feedback.any { it.text == line && latinIn(it) == listOf(form) })
                    checked.add("the answer to a missed gap")
                }
                if (ex is org.latinteacher.app.exercise.BuildExercise) {
                    assertTrue("what the author wrote is Latin", feedback.any { ex.sentence.text in latinIn(it) })
                }
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            steps++
            assertTrue("the session does not end", steps < 40)
        }
        assertTrue("several kinds of exercise were looked at: $checked", checked.size >= 3)

        // an answer to a question on a passage may name a Latin word in the course's markup: it is shown
        // without its stars, and marked
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        val passage = vm.content!!.passages.first { p -> p.questions.any { q -> q.options.any { '*' in it } } }
        rule.runOnUiThread { vm.setUnlockAll(true) }
        rule.onNodeWithTag("tab-library").performClick()
        rule.onNodeWithTag("passage-${passage.id}").performScrollTo().performClick()
        rule.onNodeWithTag("finish-reading").performClick()   // it stands under the text, outside what scrolls
        rule.waitForIdle()
        var starred = 0
        while (vm.session != null) {
            val ex = vm.session!!.current as PassageExercise
            for (option in ex.options.filter { '*' in it }) {
                val text = rule.onNodeWithTag("answer-${ex.options.indexOf(option)}").performScrollTo().fetchSemanticsNode().config
                    .getOrNull(SemanticsProperties.Text).orEmpty().first()
                assertFalse(text.text, '*' in text.text)
                assertTrue(text.text, latinIn(text).isNotEmpty())
                starred++
            }
            answer(ex, correctly = true)
            rule.onNodeWithTag("check").performClick()
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        assertTrue("answers that name a Latin word were seen", starred > 0)
    }

    /** Plays the session on screen to its end; returns the number of exercises answered. */
    private fun play(vm: AppViewModel, shots: String? = null, missOnce: Boolean = false): Int {
        var steps = 0
        var missed = !missOnce
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            if (shots != null && seen.add("$shots-$kind")) shot("$shots-$kind")
            val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
            if (wrong) missed = true
            heard.clear()
            answer(ex, correctly = !wrong)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
            }
            assertVerdictHeard(ex, correctly = !wrong)
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            // going on makes no sound, unless it ends the lesson, the review, the drill or the reading
            if (vm.screen is Screen.LessonDone) assertHeard(Sound.LESSON) else assertHeard()
            steps++
            assertTrue("the session does not end", steps < 40)
        }
        return steps
    }

    @Test
    fun aFreezeKeepsTheStreakAndTheAppIsWholeWithoutIt() {
        waitForTag("path")
        val vm = vm()
        val day = LocalDate.of(2026, 12, 20)
        /** Earns something on each of these days, as lessons would have, and has the app read its record again. */
        fun practised(days: Iterable<LocalDate>) {
            val store = ProgressStore(rule.activity.application)
            for (d in days) store.addXp(10, d)
            store.close()
            rule.runOnUiThread { vm.setStreakFreeze(vm.progress.streakFreeze) }
            rule.waitForIdle()
        }
        val had = Extras.streakFreeze
        val hadSounds = Extras.sounds
        try {
            Extras.streakFreeze = true
            // a week of practice earns a freeze, and the streak card says so
            rule.runOnUiThread { vm.clock = { day.minusDays(2) } }
            practised((3L..9L).map { day.minusDays(it) })
            rule.onNodeWithTag("streak").assertTextContains("7", substring = true)
            rule.onNodeWithTag("streak-freezes").assertTextEquals("1 freeze in hand")
            shot("32-streak-freeze-in-hand")
            // a day is missed, the next is not: the streak has gone on, and the freeze is spent
            practised(listOf(day.minusDays(1)))
            rule.runOnUiThread { vm.clock = { day } }
            rule.waitForIdle()
            rule.onNodeWithTag("streak").assertTextContains("8", substring = true)
            rule.onAllNodesWithTag("streak-freezes").assertCountEquals(0)
            rule.onNodeWithTag("profile").performClick()
            rule.onNodeWithTag("streak-freeze").performScrollTo().assertIsDisplayed()
            rule.onNodeWithTag("streak-freeze-now", useUnmergedTree = true)
                .assertTextContains("You have 0 freezes in hand. The last one was used on", substring = true)
            shot("32-streak-freeze-profile")
            // switched off, the streak is days in a row again; switched on, nothing has been lost
            rule.onNodeWithTag("streak-freeze").performClick()
            rule.waitForIdle()
            assertFalse(vm.progress.streakFreeze)
            assertEquals(1, vm.progress.streak(day))
            rule.onAllNodesWithTag("streak-freeze-now", useUnmergedTree = true).assertCountEquals(0)
            rule.onNodeWithTag("streak-freeze").performClick()
            rule.waitForIdle()
            assertEquals(8, vm.progress.streak(day))

            // a build without the extras: days in a row, no switch, nothing about freezes anywhere
            Extras.streakFreeze = false
            Extras.sounds = false
            rule.runOnUiThread { vm.setStreakFreeze(true) }
            rule.waitForIdle()
            assertEquals(1, vm.progress.streak(day))
            rule.onAllNodesWithTag("streak-freeze").assertCountEquals(0)
            rule.onAllNodesWithTag("sounds").assertCountEquals(0)
            rule.onNodeWithTag("review-constructions").assertExists()
            shot("32-profile-without-extras")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            rule.onNodeWithTag("streak").assertTextContains("1", substring = true)
            rule.onAllNodesWithTag("streak-freezes").assertCountEquals(0)
            // and a week in a row earns nothing there
            practised((0L..0L).map { day.minusDays(it) })
            rule.runOnUiThread { vm.clock = { day.plusDays(6) } }
            practised((1L..6L).map { day.plusDays(it) })
            rule.onNodeWithTag("streak").assertTextContains("8", substring = true)
            rule.onAllNodesWithTag("streak-freezes").assertCountEquals(0)
        } finally {
            Extras.streakFreeze = had
            Extras.sounds = hadSounds
        }
    }

    /**
     * The sounds for an answer (roadmap R8). Each verdict is heard when it is given: a right answer, a wrong
     * one, and each pair of the board as it is matched or refused. Going on is silent, until it ends the lesson,
     * which has a sound of its own. The switch in Profile silences all of it and is kept in a file of its own.
     * The same lesson is then played as in a build without the extra: no switch, and nothing is heard.
     */
    @Test
    fun aVerdictAndAFinishedLessonAreHeardUnlessSwitchedOff() {
        waitForTag("path")
        val vm = vm()
        val app = rule.activity.application
        val had = Extras.sounds
        try {
            Extras.sounds = true
            // the phone's volume keys set the volume the sounds are played at, on every Android
            rule.activityRule.scenario.recreate()
            assertEquals(android.media.AudioManager.STREAM_MUSIC, volumeKeys())
            heard.clear()
            rule.runOnUiThread { vm.startLesson(0, 0) }
            assertHeard()

            // the board of pairs: one side picked is no pair yet; a wrong pair; then each right one
            val board = vm.session!!.current as PairsExercise
            val first = board.latin.first()
            rule.onNodeWithTag("latin-$first").performClick()
            assertHeard()
            rule.onNodeWithTag("english-${board.english.first { it != board.pairs.getValue(first) }}").performClick()
            assertHeard(Sound.WRONG)
            for (la in board.latin) {
                rule.onNodeWithTag("latin-$la").performClick()
                rule.onNodeWithTag("english-${board.pairs.getValue(la)}").performClick()
                assertHeard(Sound.RIGHT)
            }
            // leaving the board judges nothing more
            rule.onNodeWithTag("continue").performClick()
            assertHeard()

            // the rest of the lesson, with one answer missed: choosing is silent, the check is heard, and going
            // on is silent until it ends the lesson
            var missed = false
            var steps = 0
            while (vm.session != null) {
                val ex = vm.session!!.current!!
                val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
                answer(ex, correctly = !wrong)
                if (ex !is PairsExercise) {
                    assertHeard()
                    rule.onNodeWithTag("check").performClick()
                }
                assertVerdictHeard(ex, correctly = !wrong)
                if (wrong) missed = true
                val last = vm.session!!.let { it.position == it.queue.size - 1 }
                rule.onNodeWithTag("continue").performClick()
                if (last) assertHeard(Sound.LESSON) else assertHeard()
                assertTrue("the lesson does not end", ++steps < 40)
            }
            assertTrue("an answer was missed, and heard as missed", missed)
            assertTrue(vm.screen is Screen.LessonDone)
            // the phone is turned and the last screen is drawn again: the sound went with the moment, not the screen
            rule.activityRule.scenario.recreate()
            rule.onNodeWithTag("done-title").assertIsDisplayed()
            assertHeard()
            rule.onNodeWithTag("continue").performClick()
            assertHeard()

            // the switch in Profile: on at first; switched off, a whole lesson is silent
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("sounds").performScrollTo().assertIsDisplayed().assertIsOn()
            shot("36-profile-sounds")
            rule.onNodeWithTag("sounds").performClick()
            rule.onNodeWithTag("sounds").assertIsOff()
            soundsOn = false
            // it is kept in a file of its own, and the record of progress knows nothing of it
            assertFalse(app.getSharedPreferences(Sounds.FILE, android.content.Context.MODE_PRIVATE).getBoolean(Sounds.ON, true))
            ProgressStore(app).let { store ->
                assertEquals("absent", store.setting("sounds", "absent"))
                store.close()
            }
            val whenSwitchedOff = askedToHear
            rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
            rule.waitForIdle()
            assertTrue(play(vm, missOnce = true) > 3)
            assertTrue(vm.screen is Screen.LessonDone)
            assertEquals("switched off, nothing was asked of the player", whenSwitchedOff, askedToHear)
            rule.onNodeWithTag("continue").performClick()

            // switched on again, a verdict is heard again
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("sounds").performScrollTo().assertIsOff().performClick()
            rule.onNodeWithTag("sounds").assertIsOn()
            soundsOn = true
            rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
            rule.waitForIdle()
            assertTrue(play(vm, missOnce = true) > 3)
            assertTrue("switched on again, the lesson was heard", askedToHear > whenSwitchedOff + 3)
            rule.onNodeWithTag("continue").performClick()

            // a build without the extra: Profile has no switch, and the lesson is silent from end to end
            Extras.sounds = false
            val withoutTheExtra = askedToHear
            rule.runOnUiThread { vm.tab(Screen.Path); vm.open(Screen.Profile) }
            rule.onNodeWithTag("review-constructions").assertExists()
            rule.onAllNodesWithTag("sounds").assertCountEquals(0)
            // and the volume keys are left as Android has them
            rule.activityRule.scenario.recreate()
            val plain = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup()
            val asAndroidHasThem = plain.get().volumeControlStream
            plain.pause().stop().destroy()
            assertNotEquals(android.media.AudioManager.STREAM_MUSIC, asAndroidHasThem)
            assertEquals(asAndroidHasThem, volumeKeys())
            rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
            rule.waitForIdle()
            assertTrue(play(vm, missOnce = true) > 3)
            assertTrue(vm.screen is Screen.LessonDone)
            assertEquals("without the extra, nothing was asked of the player", withoutTheExtra, askedToHear)
        } finally {
            Extras.sounds = had
        }
    }

    @Test
    fun constructionsAndScansionComeBackUnlessSwitchedOff() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.runOnUiThread { vm.setUnlockAll(true) }
        // a lesson on purpose and result clauses, and one on the hexameter
        for (id in listOf("5.02", "7.02")) {
            val unit = content.units.first { it.id == id }.n
            rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(unit, 0) }
            rule.waitForIdle()
            play(vm)
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        val learnt = vm.progress.items.values
        assertTrue("uses are remembered: ${learnt.map { it.key }}", learnt.any { it.isUse })
        assertTrue("scansion is remembered", learnt.any { it.isVerse })

        val later = LocalDate.now().plusDays(5)
        rule.runOnUiThread { vm.clock = { later }; vm.tab(Screen.Practice) }
        rule.waitForIdle()
        rule.onNodeWithTag("review-due").assertIsDisplayed()
        shot("30-practise-constructions-due")
        val due = vm.progress.due(later)
        assertTrue(due.any { it.isConstruction })
        rule.onNodeWithTag("start-review").performClick()
        rule.waitForIdle()
        fun isConstruction(ex: Exercise) =
            ex is ScanExercise || ex is SyllableExercise || ex is ParseExercise && ex.kind == QuestionKind.USE
        val asked = vm.session!!.queue.count(::isConstruction)
        assertTrue("$asked constructions in the review", asked in 1..3)
        play(vm, shots = "31-review")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertTrue("a construction that was right moves away",
            vm.progress.due(later).count { it.isConstruction } < due.count { it.isConstruction })

        // switched off in Profile: the review is one of words and forms, and nothing is forgotten
        val kept = vm.progress.items.size
        rule.runOnUiThread { vm.setReviewConstructions(false) }
        rule.waitForIdle()
        assertTrue(vm.progress.due(later).none { it.isConstruction })
        assertEquals(kept, vm.progress.items.size)
        rule.runOnUiThread { vm.startReview(anyway = true) }
        rule.waitForIdle()
        assertTrue(vm.session!!.queue.none(::isConstruction))
        play(vm)
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        shot("32-practise-words-and-forms-only")
        rule.runOnUiThread { vm.setReviewConstructions(true) }
        rule.waitForIdle()
        assertTrue(vm.progress.reviewItems.any { it.isConstruction })
    }

    @Test
    fun whatWasLearntComesBackAndPassagesCanBeRead() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!

        // before the first lesson there is nothing to review
        rule.onNodeWithTag("tab-practice").performClick()
        rule.onNodeWithTag("review-empty").assertIsDisplayed()
        shot("20-practise-empty")

        // one lesson: its words and forms are remembered, and none is due the same day
        rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(0, 0) }
        rule.waitForIdle()
        play(vm)
        rule.onNodeWithTag("continue").performClick()
        val learnt = vm.progress.items
        assertTrue("forms are remembered: ${learnt.keys}", learnt.keys.count { it.startsWith("f:") } >= 3)
        assertTrue("words are remembered", learnt.keys.count { it.startsWith("w:") } >= 5)
        assertTrue(learnt.values.all { it.due > LocalDate.now().toEpochDay() })
        rule.onNodeWithTag("tab-practice").performClick()
        rule.onNodeWithTag("review-none").assertIsDisplayed()
        shot("21-practise-nothing-due")

        // five days later they are due
        val later = LocalDate.now().plusDays(5)
        rule.runOnUiThread { vm.clock = { later } }
        rule.waitForIdle()
        rule.onNodeWithTag("review-due").assertIsDisplayed()
        shot("22-practise-due")
        val dueBefore = vm.progress.due(later).size
        assertEquals(learnt.size, dueBefore)

        rule.onNodeWithTag("start-review").performClick()
        rule.waitForIdle()
        val session = vm.session!!
        assertEquals(Activity.REVIEW, session.activity)
        val planned = session.total
        // How many depends on what the lesson happened to teach: five words and three forms can make as little as
        // one board of pairs and one table. This line used to ask for five at least, and failed by chance; the
        // builder promises no least number, only never more than its size.
        assertTrue("a review has $planned exercises", planned <= ReviewBuilder.SIZE)
        val steps = play(vm, shots = "23-review", missOnce = true)
        assertEquals(planned + 1, steps)
        val done = vm.screen as Screen.LessonDone
        assertEquals(Activity.REVIEW, done.activity)
        assertEquals(10, done.xp)
        shot("24-review-done")
        val after = vm.progress
        assertTrue("fewer are due after the review", after.due(later).size < dueBefore)
        assertEquals("the missed form is marked as forgotten", 1, after.items.values.count { it.lapses == 1 })
        assertTrue("what was right moves further away",
            after.items.values.filter { it.key in learnt && it.last == later.toEpochDay() && it.lastRight }
                .all { it.due - it.last > 4 })
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        shot("25-practise-after")

        // a table drill
        rule.onNodeWithTag("drill-decl1.porta").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(Activity.DRILL, vm.session!!.activity)
        assertEquals(5, play(vm, shots = "26-drill"))
        assertEquals(Activity.DRILL, (vm.screen as Screen.LessonDone).activity)
        rule.onNodeWithTag("continue").performClick()

        // the passages are closed until their unit is finished
        rule.onNodeWithTag("tab-library").performClick()
        shot("27-library-locked")
        rule.onNodeWithTag("passage-john-1").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Library, vm.screen)
        rule.runOnUiThread { vm.setUnlockAll(true) }
        rule.waitForIdle()
        shot("28-library")
        for (pack in content.passages.map { it.pack }.distinct()) rule.onNodeWithTag("pack-$pack").assertExists()
        rule.onNodeWithTag("pack-Virgil").performScrollTo()
        shot("28-library-packs")
        rule.onNodeWithTag("passage-john-1").performScrollTo()

        // prose: tap a word, show the English, finish
        rule.onNodeWithTag("passage-john-1").performClick()
        rule.onNodeWithTag("passage-title").assertTextEquals("In the beginning")
        rule.onNodeWithTag("word-0-1").performClick()                      // principio
        rule.onNodeWithTag("word-parse").assertTextContains("ablative singular", substring = true)
        rule.onAllNodesWithTag("english-toggle")[0].performClick()
        rule.onNodeWithTag("english").assertIsDisplayed()
        shot("29-reader-prose")
        val xpBefore = vm.progress.totalXp
        rule.onNodeWithTag("finish-reading").performClick()
        rule.waitForIdle()

        // its questions follow: one is missed and comes back, and only then does the passage count as read
        val questions = vm.session!!
        assertEquals(Activity.READING, questions.activity)
        assertEquals(content.passages.first { it.id == "john-1" }.questions.size, questions.total)
        assertEquals(null, vm.progress.passagesRead["john-1"])
        shot("30-question")
        val first = questions.current as PassageExercise
        answer(first, correctly = false)
        rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("feedback-wrong").assertIsDisplayed()
        shot("30-question-missed")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(questions.total, play(vm))
        assertEquals(Activity.READING, (vm.screen as Screen.LessonDone).activity)
        assertEquals(xpBefore + 15, vm.progress.totalXp)
        assertEquals(1, vm.progress.passagesRead["john-1"])
        shot("30-reader-done")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Library, vm.screen)

        // every passage opens; a word with a note shows it
        for (p in content.passages) {
            rule.onNodeWithTag("passage-${p.id}").performScrollTo().performClick()
            rule.onNodeWithTag("passage-title").assertTextEquals(p.title)
            val noted = p.sentences.withIndex().firstNotNullOfOrNull { (i, s) ->
                s.tokens.firstOrNull { it.note != null }?.let { i to it }
            }
            if (noted != null) {
                rule.onNodeWithTag("word-${noted.first}-${noted.second.n}").performScrollTo().performClick()
                rule.onNodeWithTag("word-note").assertIsDisplayed()
            }
            if (p.verse) {
                rule.onNodeWithTag("english-toggle").performScrollTo().performClick()
                rule.onAllNodesWithTag("english")[0].performScrollTo().assertIsDisplayed()
            }
            shot("31-reader-${p.id}")
            if (p.lines.isNotEmpty()) {
                // a poem in a metre the course teaches can be shown scanned, and turned back to its words
                rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
                rule.onNodeWithTag("scanned-0").performScrollTo().assertIsDisplayed()
                rule.onAllNodesWithTag("word-0-0").assertCountEquals(0)
                shot("31-reader-${p.id}-scanned")
                rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
                rule.onNodeWithTag("word-0-0").performScrollTo().assertIsDisplayed()
            } else {
                rule.onAllNodesWithTag("scansion-toggle").assertCountEquals(0)
            }
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }

        // the reference: a grammar card, the tables, and a word looked up
        rule.onNodeWithTag("tab-reference").performClick()
        shot("32-reference-grammar")
        rule.onNodeWithTag("ref-card-2-0").performScrollTo().performClick()
        rule.onNodeWithTag("card-title").assertTextEquals(content.cards.getValue(2)[0].title)
        shot("33-reference-card")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("section-tables").performClick()
        shot("34-reference-tables")
        rule.onNodeWithTag("section-dictionary").performClick()
        rule.onNodeWithTag("dictionary-count").assertTextContains(content.words.size.toString(), substring = true)
        rule.onNodeWithTag("search").performTextInput("aqu")
        rule.waitForIdle()
        rule.onNodeWithTag("entry-aqua").performClick()
        shot("35-reference-dictionary")
        rule.onNodeWithTag("entry-detail", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("search").performTextInput("zzz")
        rule.onNodeWithTag("nothing").assertIsDisplayed()

        // back from a tab leads to the path
        rule.runOnUiThread { assertTrue(vm.back()) }
        assertEquals(Screen.Path, vm.screen)
    }
}
